package com.library.exception;

/** Base checked exception for library rules. Demonstrates: custom exceptions. */
public class LibraryException extends Exception {
    public LibraryException(String message) { super(message); }
}
