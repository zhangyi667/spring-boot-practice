package com.example.springbootpractice.library;

public class BookNotFoundException extends RuntimeException {

    public BookNotFoundException(String bookId) {
        super("Book not found in catalog: " + bookId);
    }
}
