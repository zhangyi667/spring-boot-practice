package com.example.springbootpractice.library;

public class BookAlreadyBorrowedException extends RuntimeException {

    public BookAlreadyBorrowedException(String memberId, String bookId) {
        super("Member " + memberId + " is already holding book " + bookId);
    }
}
