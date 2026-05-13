package com.example.springbootpractice.library;

import com.example.springbootpractice.common.LibraryValidator;
import org.springframework.web.server.NotAcceptableStatusException;

import java.util.*;

/**
 * In-memory library catalog and lending service.
 *
 * The starter implements catalog operations only. The candidate is expected to
 * add the borrow / return / availability behaviour driven by tests.
 */
public class Library {

    private final Map<String, Book> catalog = new HashMap<>();
    private final Map<String, Integer> copiesAvailable = new HashMap<>();
    private final Map<String, Set<String>> borrowRecord = new HashMap<>(); // memberId, set ofbookId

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

    public Optional<Book> borrowBook(String memberId, String bookId) {
        if (!LibraryValidator.validateBorrowAction(memberId, bookId, catalog, availableCopies(bookId), borrowRecord)) {
            return Optional.empty();
        }
        //borrowRecord, availableCopies
        //todo: thread safe
        borrowRecord.computeIfAbsent(memberId, k -> new HashSet<>());
        borrowRecord.get(memberId).add(bookId);
        copiesAvailable.merge(bookId, -1, Integer::sum);
        return Optional.of(catalog.get(bookId));
    }

    public Optional<Book> returnBook(String memberId, String bookId) {
        if (!LibraryValidator.validateReturnAction(memberId, bookId, catalog, availableCopies(bookId), borrowRecord)) {
            return Optional.empty();
        }
        borrowRecord.computeIfAbsent(memberId, k -> new HashSet<>());
        if (!borrowRecord.get(memberId).contains(bookId)) {
            throw new NotAcceptableStatusException(String.format("The member %s is returning book %s that they haven't borrowed", memberId, bookId));
        }
        borrowRecord.get(memberId).remove(bookId);
        copiesAvailable.merge(bookId, 1, Integer::sum);
        return Optional.of(catalog.get(bookId));
    }

    public Set<String> booksBorrowedBy(String memberId) {
        return borrowRecord.getOrDefault(memberId, Set.of());
    }

}
