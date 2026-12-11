package com.library.exception;

public class ItemNotAvailableException extends LibraryException {
    public ItemNotAvailableException(String itemId) {
        super("Item " + itemId + " is already borrowed");
    }
}
