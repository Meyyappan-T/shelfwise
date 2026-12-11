package com.library;

import com.library.exception.BorrowLimitExceededException;
import com.library.exception.ItemNotAvailableException;
import com.library.exception.ItemNotFoundException;
import com.library.model.Book;
import com.library.model.Genre;
import com.library.model.Magazine;
import com.library.model.Member;
import com.library.service.LibraryService;

import java.time.LocalDate;

/**
 * Plain-Java tests (no libraries needed). Run with:  java -cp out com.library.LibraryServiceTest
 */
public class LibraryServiceTest {

    private static int passed = 0, failed = 0;

    public static void main(String[] args) throws Exception {
        borrowAndReturnOnTime();
        lateReturnHasFine();
        cannotBorrowTwice();
        borrowLimitEnforced();
        unknownItemThrows();
        searchIsCaseInsensitive();
        magazineLoanIsShorter();

        System.out.println("\nPassed: " + passed + ", Failed: " + failed);
        if (failed > 0) System.exit(1);
    }

    private static LibraryService sample() throws Exception {
        LibraryService s = new LibraryService();
        s.addItem(new Book("B1", "Clean Code", "Robert Martin", 2008, Genre.TECHNOLOGY));
        s.addItem(new Book("B2", "Effective Java", "Joshua Bloch", 2018, Genre.TECHNOLOGY));
        s.addItem(new Book("B3", "The Alchemist", "Paulo Coelho", 1988, Genre.FICTION));
        s.addItem(new Book("B4", "Wings of Fire", "A P J Abdul Kalam", 1999, Genre.HISTORY));
        s.addItem(new Magazine("G1", "Tech Today", 2026, 42));
        s.registerMember(new Member("M1", "Asha"));
        return s;
    }

    private static final LocalDate DAY = LocalDate.of(2026, 1, 1);

    static void borrowAndReturnOnTime() throws Exception {
        LibraryService s = sample();
        s.borrowItem("B1", "M1", DAY);
        check("item marked borrowed", !s.findItem("B1").isAvailable());
        long fine = s.returnItem("B1", DAY.plusDays(10));
        check("no fine when on time", fine == 0);
        check("item available again", s.findItem("B1").isAvailable());
    }

    static void lateReturnHasFine() throws Exception {
        LibraryService s = sample();
        s.borrowItem("B1", "M1", DAY);                       // due in 14 days
        long fine = s.returnItem("B1", DAY.plusDays(17));    // 3 days late
        check("fine is 3 x 5 = 15", fine == 15);
    }

    static void cannotBorrowTwice() throws Exception {
        LibraryService s = sample();
        s.registerMember(new Member("M2", "Ravi"));
        s.borrowItem("B1", "M1", DAY);
        expect("borrowed item rejected", ItemNotAvailableException.class,
                () -> s.borrowItem("B1", "M2", DAY));
    }

    static void borrowLimitEnforced() throws Exception {
        LibraryService s = sample();
        s.borrowItem("B1", "M1", DAY);
        s.borrowItem("B2", "M1", DAY);
        s.borrowItem("B3", "M1", DAY);
        expect("4th borrow rejected", BorrowLimitExceededException.class,
                () -> s.borrowItem("B4", "M1", DAY));
    }

    static void unknownItemThrows() throws Exception {
        LibraryService s = sample();
        expect("unknown id rejected", ItemNotFoundException.class, () -> s.findItem("NOPE"));
    }

    static void searchIsCaseInsensitive() throws Exception {
        LibraryService s = sample();
        check("search 'java' finds Effective Java", s.searchByTitle("JAVA").size() == 1);
    }

    static void magazineLoanIsShorter() throws Exception {
        LibraryService s = sample();
        check("magazine due in 7 days",
                s.borrowItem("G1", "M1", DAY).getDueDate().equals(DAY.plusDays(7)));
    }

    // ---------- tiny test helpers ----------

    interface Action { void run() throws Exception; }

    static void check(String name, boolean ok) {
        if (ok) { passed++; System.out.println("PASS  " + name); }
        else    { failed++; System.out.println("FAIL  " + name); }
    }

    static void expect(String name, Class<? extends Exception> type, Action action) {
        try {
            action.run();
            check(name + " (no exception thrown)", false);
        } catch (Exception e) {
            check(name, type.isInstance(e));
        }
    }
}
