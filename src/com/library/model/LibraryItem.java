package com.library.model;

import java.util.Objects;

/**
 * Abstract base class for everything the library lends out.
 * Demonstrates: abstraction, encapsulation, constructors, equals/hashCode.
 */
public abstract class LibraryItem implements Borrowable, Comparable<LibraryItem> {

    private final String id;
    private final String title;
    private final int year;
    private boolean available = true;
    private String borrowedBy;           // member id, null when on the shelf

    protected LibraryItem(String id, String title, int year) {
        if (id == null || id.isBlank()) throw new IllegalArgumentException("Id is required");
        if (title == null || title.isBlank()) throw new IllegalArgumentException("Title is required");
        this.id = id.trim();
        this.title = title.trim();
        this.year = year;
    }

    /** Each subtype decides how long it can be borrowed (polymorphism). */
    public abstract int getLoanDays();

    /** Short label such as "BOOK" or "MAGAZINE". */
    public abstract String getType();

    /** Line used when saving to a file. */
    public abstract String toCsv();

    @Override
    public void borrow(String memberId) {
        this.available = false;
        this.borrowedBy = memberId;
    }

    @Override
    public void giveBack() {
        this.available = true;
        this.borrowedBy = null;
    }

    @Override
    public boolean isAvailable() { return available; }

    public String getId()          { return id; }
    public String getTitle()       { return title; }
    public int getYear()           { return year; }
    public String getBorrowedBy()  { return borrowedBy; }

    @Override
    public int compareTo(LibraryItem other) {
        return this.title.compareToIgnoreCase(other.title);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof LibraryItem)) return false;
        return id.equals(((LibraryItem) o).id);
    }

    @Override
    public int hashCode() { return Objects.hash(id); }

    @Override
    public String toString() {
        return String.format("%-8s %-6s %-35s %4d  %s",
                getType(), id, title, year,
                available ? "Available" : "Borrowed by " + borrowedBy);
    }
}
