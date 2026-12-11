package com.library.util;

import com.library.exception.LibraryException;
import com.library.model.Book;
import com.library.model.Genre;
import com.library.model.Magazine;
import com.library.model.Member;
import com.library.service.LibraryService;

/** A few starter records so the app isn't empty on the first run. */
public final class SampleData {

    private SampleData() { }

    public static void fill(LibraryService lib) {
        try {
            lib.addItem(new Book(lib.nextItemId(), "Effective Java", "Joshua Bloch", 2018, Genre.TECHNOLOGY));
            lib.addItem(new Book(lib.nextItemId(), "Clean Code", "Robert Martin", 2008, Genre.TECHNOLOGY));
            lib.addItem(new Book(lib.nextItemId(), "Head First Java", "Kathy Sierra", 2022, Genre.TECHNOLOGY));
            lib.addItem(new Book(lib.nextItemId(), "Wings of Fire", "A P J Abdul Kalam", 1999, Genre.HISTORY));
            lib.addItem(new Book(lib.nextItemId(), "The Discovery of India", "Jawaharlal Nehru", 1946, Genre.HISTORY));
            lib.addItem(new Book(lib.nextItemId(), "The Alchemist", "Paulo Coelho", 1988, Genre.FICTION));
            lib.addItem(new Book(lib.nextItemId(), "Malgudi Days", "R K Narayan", 1943, Genre.FICTION));
            lib.addItem(new Book(lib.nextItemId(), "A Brief History of Time", "Stephen Hawking", 1988, Genre.SCIENCE));
            lib.addItem(new Magazine(lib.nextItemId(), "Tech Today", 2026, 42));
            lib.addItem(new Magazine(lib.nextItemId(), "Science Monthly", 2026, 118));
            lib.registerMember(new Member(lib.nextMemberId(), "Asha Menon"));
            lib.registerMember(new Member(lib.nextMemberId(), "Ravi Kumar"));
            lib.registerMember(new Member(lib.nextMemberId(), "Priya Sharma"));
        } catch (LibraryException e) {
            System.out.println("Sample data error: " + e.getMessage());
        }
    }
}
