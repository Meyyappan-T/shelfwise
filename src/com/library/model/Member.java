package com.library.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Demonstrates: encapsulation, static members, defensive copies. */
public class Member {

    public static final int MAX_BORROW_LIMIT = 3;
    private static int count = 0;            // shared by all members

    private final String id;
    private final String name;
    private final List<String> borrowedItemIds = new ArrayList<>();

    public Member(String id, String name) {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Name is required");
        this.id = id;
        this.name = name.trim();
        count++;
    }

    public static int getCount() { return count; }

    public String getId()   { return id; }
    public String getName() { return name; }

    /** Read-only view so outside code cannot change the list directly. */
    public List<String> getBorrowedItemIds() {
        return Collections.unmodifiableList(borrowedItemIds);
    }

    public boolean canBorrow() { return borrowedItemIds.size() < MAX_BORROW_LIMIT; }

    public void addBorrowed(String itemId)    { borrowedItemIds.add(itemId); }
    public void removeBorrowed(String itemId) { borrowedItemIds.remove(itemId); }

    @Override
    public String toString() {
        return String.format("%-6s %-20s borrowed: %d/%d",
                id, name, borrowedItemIds.size(), MAX_BORROW_LIMIT);
    }
}
