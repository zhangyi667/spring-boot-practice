package com.example.springbootpractice.library;

public class BookNotBorrowedException extends RuntimeException {

    public BookNotBorrowedException(String memberId, String bookId) {
        super("Member " + memberId + " has not borrowed book " + bookId);
    }
}
