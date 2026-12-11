package com.library.exception;

public class ItemNotFoundException extends LibraryException {
    public ItemNotFoundException(String what, String id) {
        super(what + " not found: " + id);
    }
}
