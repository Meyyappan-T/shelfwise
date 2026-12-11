package com.library;

import com.library.exception.LibraryException;
import com.library.model.Book;
import com.library.model.Genre;
import com.library.model.LibraryItem;
import com.library.model.Loan;
import com.library.model.Magazine;
import com.library.model.Member;
import com.library.service.LibraryService;
import com.library.util.FileStorage;
import com.library.util.SampleData;

import java.io.IOException;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

/**
 * Console menu for the Library Management System.
 * Demonstrates: Scanner input, loops, switch, input validation, try/catch.
 */
public class Main {

    private static final String DATA_FOLDER = "data";

    private final LibraryService library = new LibraryService();
    private final FileStorage storage = new FileStorage(DATA_FOLDER);
    private final Scanner in = new Scanner(System.in);

    public static void main(String[] args) {
        new Main().run();
    }

    private void run() {
        loadOrSeed();
        System.out.println("=== Library Management System ===");

        boolean running = true;
        while (running) {
            printMenu();
            int choice = readInt("Choose an option: ");
            try {
                switch (choice) {
                    case 1:  addBook(); break;
                    case 2:  addMagazine(); break;
                    case 3:  registerMember(); break;
                    case 4:  printItems(library.getAllItems()); break;
                    case 5:  printItems(library.availableItems()); break;
                    case 6:  search(); break;
                    case 7:  borrow(); break;
                    case 8:  giveBack(); break;
                    case 9:  printMembers(); break;
                    case 10: printOverdue(); break;
                    case 11: printReport(); break;
                    case 0:  running = false; break;
                    default: System.out.println("Please pick a number from the menu.");
                }
            } catch (LibraryException e) {
                System.out.println("Error: " + e.getMessage());
            } catch (IllegalArgumentException e) {
                System.out.println("Invalid input: " + e.getMessage());
            }
        }
        save();
        System.out.println("Goodbye!");
    }

    private void printMenu() {
        System.out.println();
        System.out.println(" 1. Add book            7. Borrow item");
        System.out.println(" 2. Add magazine        8. Return item");
        System.out.println(" 3. Register member     9. List members");
        System.out.println(" 4. List all items     10. Overdue loans");
        System.out.println(" 5. List available     11. Reports");
        System.out.println(" 6. Search by title     0. Save and exit");
    }

    // ---------- menu actions ----------

    private void addBook() throws LibraryException {
        String title = readText("Title: ");
        String author = readText("Author: ");
        int year = readInt("Year: ");
        System.out.print("Genre (");
        for (Genre g : Genre.values()) System.out.print(g.getLabel() + " ");
        Genre genre = Genre.from(readText("): "));
        Book book = new Book(newItemId(), title, author, year, genre);
        library.addItem(book);
        System.out.println("Added: " + book);
    }

    private void addMagazine() throws LibraryException {
        String title = readText("Title: ");
        int year = readInt("Year: ");
        int issue = readInt("Issue number: ");
        Magazine mag = new Magazine(newItemId(), title, year, issue);
        library.addItem(mag);
        System.out.println("Added: " + mag);
    }

    private void registerMember() throws LibraryException {
        String name = readText("Member name: ");
        Member m = new Member(newMemberId(), name);
        library.registerMember(m);
        System.out.println("Registered " + m.getName() + " with id " + m.getId());
    }

    private void search() {
        String keyword = readText("Keyword: ");
        List<LibraryItem> results = library.searchByTitle(keyword);
        if (results.isEmpty()) System.out.println("No matches.");
        else printItems(results);
    }

    private void borrow() throws LibraryException {
        String itemId = readText("Item id: ").toUpperCase();
        String memberId = readText("Member id: ").toUpperCase();
        Loan loan = library.borrowItem(itemId, memberId, LocalDate.now());
        System.out.println("Borrowed. Due back on " + loan.getDueDate());
    }

    private void giveBack() throws LibraryException {
        String itemId = readText("Item id: ").toUpperCase();
        long fine = library.returnItem(itemId, LocalDate.now());
        System.out.println(fine > 0 ? "Returned late. Fine: Rs " + fine : "Returned on time. No fine.");
    }

    private void printOverdue() {
        List<Loan> overdue = library.overdueLoans(LocalDate.now());
        if (overdue.isEmpty()) System.out.println("Nothing is overdue.");
        else overdue.forEach(System.out::println);
    }

    private void printReport() {
        System.out.println("Items by type:");
        for (Map.Entry<String, Long> e : library.countByType().entrySet()) {
            System.out.println("  " + e.getKey() + ": " + e.getValue());
        }
        System.out.println("Books by genre:");
        library.booksPerGenre().forEach((g, n) -> System.out.println("  " + g.getLabel() + ": " + n));
        System.out.println("Members: " + library.getAllMembers().size()
                + ", active loans: " + library.getActiveLoans().size());
    }

    private void printItems(Collection<LibraryItem> list) {
        if (list.isEmpty()) { System.out.println("No items."); return; }
        list.forEach(System.out::println);
    }

    private void printMembers() {
        Collection<Member> list = library.getAllMembers();
        if (list.isEmpty()) System.out.println("No members yet.");
        else list.forEach(System.out::println);
    }

    // ---------- startup / shutdown ----------

    private void loadOrSeed() {
        try {
            if (storage.load(library)) {
                System.out.println("Loaded saved data from '" + DATA_FOLDER + "'.");
                return;
            }
        } catch (IOException e) {
            System.out.println("Could not read saved data: " + e.getMessage());
        }
        SampleData.fill(library);
    }

    private void save() {
        try {
            storage.save(library);
            System.out.println("Saved to '" + DATA_FOLDER + "'.");
        } catch (IOException e) {
            System.out.println("Could not save: " + e.getMessage());
        }
    }

    // ---------- input helpers ----------

    private String newItemId()   { return library.nextItemId(); }
    private String newMemberId() { return library.nextMemberId(); }

    private String readText(String prompt) {
        while (true) {
            System.out.print(prompt);
            if (!in.hasNextLine()) return "";
            String s = in.nextLine().trim();
            if (!s.isEmpty()) return s;
            System.out.println("This field cannot be empty.");
        }
    }

    private int readInt(String prompt) {
        while (true) {
            System.out.print(prompt);
            if (!in.hasNextLine()) return 0;
            String s = in.nextLine().trim();
            try {
                return Integer.parseInt(s);
            } catch (NumberFormatException e) {
                System.out.println("Please enter a whole number.");
            }
        }
    }
}
