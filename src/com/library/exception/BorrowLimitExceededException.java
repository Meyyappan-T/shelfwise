package com.library.exception;

public class BorrowLimitExceededException extends LibraryException {
    public BorrowLimitExceededException(String memberId, int limit) {
        super("Member " + memberId + " already has " + limit + " items (the limit)");
    }
}
