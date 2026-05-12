package com.example.springbootpractice.library;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

/**
 * In-memory library catalog and lending service.
 *
 * The starter implements catalog operations only. The candidate is expected to
 * add the borrow / return / availability behaviour driven by tests.
 */
public class Library {

    private final Map<String, Book> catalog = new HashMap<>();
    private final Map<String, Integer> copiesAvailable = new HashMap<>();

    /**
     * Adds a new book to the catalog with the given number of copies.
     * If the book is already in the catalog, increases the number of copies.
     */
    public void addBook(Book book, int copies) {
        if (book == null) {
            throw new IllegalArgumentException("book must not be null");
        }
        if (copies <= 0) {
            throw new IllegalArgumentException("copies must be positive");
        }
        catalog.putIfAbsent(book.id(), book);
        copiesAvailable.merge(book.id(), copies, Integer::sum);
    }

    public Collection<Book> listBooks() {
        return catalog.values();
    }

    public int availableCopies(String bookId) {
        return copiesAvailable.getOrDefault(bookId, 0);
    }

    // TODO: borrowBook(memberId, bookId)
    // TODO: returnBook(memberId, bookId)
    // TODO: booksBorrowedBy(memberId)
    //
    // See CHALLENGE.md for the full requirements. Drive these out with tests.
}
