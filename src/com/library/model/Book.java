package com.library.model;

import com.library.util.Csv;

/** Demonstrates: inheritance, super(), method overriding. */
public class Book extends LibraryItem {

    private final String author;
    private final Genre genre;

    public Book(String id, String title, String author, int year, Genre genre) {
        super(id, title, year);
        this.author = author;
        this.genre = genre;
    }

    public String getAuthor() { return author; }
    public Genre getGenre()   { return genre; }

    @Override
    public int getLoanDays() { return 14; }

    @Override
    public String getType() { return "BOOK"; }

    @Override
    public String toCsv() {
        return Csv.join(getType(), getId(), getTitle(), author,
                String.valueOf(getYear()), genre.name());
    }

    @Override
    public String toString() {
        return super.toString() + "  | " + author + " (" + genre.getLabel() + ")";
    }
}
