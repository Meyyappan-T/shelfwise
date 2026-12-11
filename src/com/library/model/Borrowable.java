package com.library.model;

/**
 * Contract for anything that can be lent out.
 * Demonstrates: interfaces.
 */
public interface Borrowable {
    void borrow(String memberId);
    void giveBack();
    boolean isAvailable();
}
