package com.example.springbootpractice.library;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * In-memory library catalog and lending service.
 *
 * Thread-safe: all public mutating and reading operations are guarded by the
 * intrinsic lock on this instance. Suitable for a single-process service.
 */
public class Library {

    private static final int DEFAULT_BORROW_LIMIT = 3;

    private final Map<String, Book> catalog = new HashMap<>();
    private final Map<String, Integer> copiesAvailable = new HashMap<>();
    private final Map<String, Set<String>> borrowedByMember = new HashMap<>();
    private final int borrowLimit;

    public Library() {
        this(DEFAULT_BORROW_LIMIT);
    }

    public Library(int borrowLimit) {
        if (borrowLimit <= 0) {
            throw new IllegalArgumentException("borrowLimit must be positive");
        }
        this.borrowLimit = borrowLimit;
    }

    /**
     * Adds a new book to the catalog with the given number of copies.
     * If the book is already in the catalog, increases the number of copies.
     */
    public synchronized void addBook(Book book, int copies) {
        if (book == null) {
            throw new IllegalArgumentException("book must not be null");
        }
        if (copies <= 0) {
            throw new IllegalArgumentException("copies must be positive");
        }
        catalog.putIfAbsent(book.id(), book);
        copiesAvailable.merge(book.id(), copies, Integer::sum);
    }

    public synchronized Collection<Book> listBooks() {
        return List.copyOf(catalog.values());
    }

    public synchronized int availableCopies(String bookId) {
        return copiesAvailable.getOrDefault(bookId, 0);
    }

    /**
     * Borrows a book for the given member.
     *
     * @throws BookNotFoundException           if the book is not in the catalog
     * @throws BookAlreadyBorrowedException    if the member is already holding this book
     * @throws BorrowLimitExceededException    if the member has reached the borrow limit
     * @throws BookNotAvailableException       if no copies are currently available
     */
    public synchronized void borrowBook(String memberId, String bookId) {
        requireNonBlank(memberId, "memberId");
        requireNonBlank(bookId, "bookId");
        if (!catalog.containsKey(bookId)) {
            throw new BookNotFoundException(bookId);
        }
        Set<String> held = borrowedByMember.computeIfAbsent(memberId, k -> new HashSet<>());
        if (held.contains(bookId)) {
            throw new BookAlreadyBorrowedException(memberId, bookId);
        }
        if (held.size() >= borrowLimit) {
            throw new BorrowLimitExceededException(memberId, borrowLimit);
        }
        if (copiesAvailable.getOrDefault(bookId, 0) == 0) {
            throw new BookNotAvailableException(bookId);
        }
        held.add(bookId);
        copiesAvailable.merge(bookId, -1, Integer::sum);
    }

    /**
     * Returns a book previously borrowed by the member.
     *
     * @throws BookNotFoundException    if the book is not in the catalog
     * @throws BookNotBorrowedException if the member is not currently holding this book
     */
    public synchronized void returnBook(String memberId, String bookId) {
        requireNonBlank(memberId, "memberId");
        requireNonBlank(bookId, "bookId");
        if (!catalog.containsKey(bookId)) {
            throw new BookNotFoundException(bookId);
        }
        Set<String> held = borrowedByMember.getOrDefault(memberId, Set.of());
        if (!held.contains(bookId)) {
            throw new BookNotBorrowedException(memberId, bookId);
        }
        held.remove(bookId);
        copiesAvailable.merge(bookId, 1, Integer::sum);
    }

    public synchronized Set<Book> booksBorrowedBy(String memberId) {
        return borrowedByMember.getOrDefault(memberId, Set.of()).stream()
            .map(catalog::get)
            .collect(Collectors.toUnmodifiableSet());
    }

    private static void requireNonBlank(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
    }
}
