package com.library.util;

import com.library.exception.LibraryException;
import com.library.model.Book;
import com.library.model.Genre;
import com.library.model.LibraryItem;
import com.library.model.Loan;
import com.library.model.Magazine;
import com.library.model.Member;
import com.library.service.LibraryService;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Saves and loads the library as simple CSV files.
 * Demonstrates: file I/O, try-with-resources, checked exceptions, string parsing.
 */
public class FileStorage implements Storage {

    private final Path itemsFile;
    private final Path membersFile;
    private final Path loansFile;

    public FileStorage(String folder) {
        Path dir = Paths.get(folder);
        this.itemsFile = dir.resolve("items.csv");
        this.membersFile = dir.resolve("members.csv");
        this.loansFile = dir.resolve("loans.csv");
    }

    @Override
    public void save(LibraryService library) throws IOException {
        Files.createDirectories(itemsFile.getParent());

        List<String> itemLines = new ArrayList<>();
        for (LibraryItem item : library.getAllItems()) itemLines.add(item.toCsv());
        writeLines(itemsFile, itemLines);

        List<String> memberLines = new ArrayList<>();
        for (Member m : library.getAllMembers()) memberLines.add(Csv.join(m.getId(), m.getName()));
        writeLines(membersFile, memberLines);

        List<String> loanLines = new ArrayList<>();
        for (Loan l : library.getActiveLoans()) loanLines.add(l.toCsv());
        writeLines(loansFile, loanLines);
    }

    /** Returns true if saved data was found and loaded. */
    @Override
    public boolean load(LibraryService library) throws IOException {
        if (!Files.exists(itemsFile)) return false;

        for (String line : readLines(itemsFile)) {
            try {
                library.addItem(parseItem(line));
            } catch (LibraryException | RuntimeException e) {
                System.out.println("Skipping bad item line: " + line + " (" + e.getMessage() + ")");
            }
        }
        for (String line : readLines(membersFile)) {
            String[] p = Csv.split(line);
            try {
                library.registerMember(new Member(p[0], p[1]));
            } catch (LibraryException | RuntimeException e) {
                System.out.println("Skipping bad member line: " + line);
            }
        }
        for (String line : readLines(loansFile)) {
            String[] p = Csv.split(line);
            try {
                library.restoreLoan(new Loan(p[0], p[1], LocalDate.parse(p[2]), LocalDate.parse(p[3])));
            } catch (LibraryException | RuntimeException e) {
                System.out.println("Skipping bad loan line: " + line);
            }
        }
        return true;
    }

    @Override
    public String describe() {
        return "CSV files in " + itemsFile.getParent();
    }

    private LibraryItem parseItem(String line) {
        String[] p = Csv.split(line);
        switch (p[0]) {
            case "BOOK":
                return new Book(p[1], p[2], p[3], Integer.parseInt(p[4]), Genre.from(p[5]));
            case "MAGAZINE":
                return new Magazine(p[1], p[2], Integer.parseInt(p[3]), Integer.parseInt(p[4]));
            default:
                throw new IllegalArgumentException("Unknown type " + p[0]);
        }
    }

    private static void writeLines(Path file, List<String> lines) throws IOException {
        try (BufferedWriter w = Files.newBufferedWriter(file)) {
            for (String line : lines) {
                w.write(line);
                w.newLine();
            }
        }
    }

    private static List<String> readLines(Path file) throws IOException {
        List<String> lines = new ArrayList<>();
        if (!Files.exists(file)) return lines;
        try (BufferedReader r = Files.newBufferedReader(file)) {
            String line;
            while ((line = r.readLine()) != null) {
                if (!line.isBlank()) lines.add(line.trim());
            }
        }
        return lines;
    }
}
