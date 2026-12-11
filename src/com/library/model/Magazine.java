package com.library.model;

import com.library.util.Csv;

/** A second subtype, so polymorphism has something to show. */
public class Magazine extends LibraryItem {

    private final int issueNumber;

    public Magazine(String id, String title, int year, int issueNumber) {
        super(id, title, year);
        this.issueNumber = issueNumber;
    }

    public int getIssueNumber() { return issueNumber; }

    @Override
    public int getLoanDays() { return 7; }   // magazines go back sooner

    @Override
    public String getType() { return "MAGAZINE"; }

    @Override
    public String toCsv() {
        return Csv.join(getType(), getId(), getTitle(),
                String.valueOf(getYear()), String.valueOf(issueNumber));
    }

    @Override
    public String toString() {
        return super.toString() + "  | Issue #" + issueNumber;
    }
}
