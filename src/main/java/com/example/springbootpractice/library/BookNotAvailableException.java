package com.example.springbootpractice.library;

public class BookNotAvailableException extends RuntimeException {

    public BookNotAvailableException(String bookId) {
        super("No copies of book are currently available: " + bookId);
    }
}
