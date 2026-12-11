package com.library.model;

import com.library.util.Csv;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** One borrowing: who took what, and when it is due back. Demonstrates: java.time. */
public class Loan {

    public static final int FINE_PER_DAY = 5;   // rupees per late day

    private final String itemId;
    private final String memberId;
    private final LocalDate borrowDate;
    private final LocalDate dueDate;

    public Loan(String itemId, String memberId, LocalDate borrowDate, LocalDate dueDate) {
        this.itemId = itemId;
        this.memberId = memberId;
        this.borrowDate = borrowDate;
        this.dueDate = dueDate;
    }

    public String getItemId()      { return itemId; }
    public String getMemberId()    { return memberId; }
    public LocalDate getBorrowDate() { return borrowDate; }
    public LocalDate getDueDate()  { return dueDate; }

    public boolean isOverdue(LocalDate today) { return today.isAfter(dueDate); }

    public long fineOn(LocalDate returnDate) {
        long lateDays = ChronoUnit.DAYS.between(dueDate, returnDate);
        return lateDays > 0 ? lateDays * FINE_PER_DAY : 0;
    }

    public String toCsv() {
        return Csv.join(itemId, memberId, borrowDate.toString(), dueDate.toString());
    }

    @Override
    public String toString() {
        return String.format("Item %-6s -> Member %-6s borrowed %s, due %s",
                itemId, memberId, borrowDate, dueDate);
    }
}
