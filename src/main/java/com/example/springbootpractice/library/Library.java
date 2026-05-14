package com.example.springbootpractice.library;

import java.time.Clock;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * In-memory library catalog and lending service.
 *
 * Tracks every borrow / return as a {@link Loan} so callers can ask for a
 * member's full history. All timestamps come from the injected {@link Clock}
 * so tests can control time.
 *
 * Thread-safe: all public operations are guarded by the intrinsic lock on
 * this instance. Suitable for a single-process service.
 */
public class Library {

    private static final int DEFAULT_BORROW_LIMIT = 3;

    private final Map<String, Book> catalog = new HashMap<>();
    private final Map<String, Integer> copiesAvailable = new HashMap<>();
    private final Map<String, List<Loan>> loansByMember = new HashMap<>();
    private final int borrowLimit;
    private final Clock clock;

    public Library() {
        this(DEFAULT_BORROW_LIMIT, Clock.systemUTC());
    }

    public Library(int borrowLimit) {
        this(borrowLimit, Clock.systemUTC());
    }

    public Library(int borrowLimit, Clock clock) {
        if (borrowLimit <= 0) {
            throw new IllegalArgumentException("borrowLimit must be positive");
        }
        this.borrowLimit = borrowLimit;
        this.clock = Objects.requireNonNull(clock, "clock");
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
     * Borrows a book for the given member and records an open loan.
     *
     * @throws BookNotFoundException        if the book is not in the catalog
     * @throws BookAlreadyBorrowedException if the member is already holding this book
     * @throws BorrowLimitExceededException if the member has reached the borrow limit
     * @throws BookNotAvailableException    if no copies are currently available
     */
    public synchronized void borrowBook(String memberId, String bookId) {
        requireNonBlank(memberId, "memberId");
        requireNonBlank(bookId, "bookId");
        if (!catalog.containsKey(bookId)) {
            throw new BookNotFoundException(bookId);
        }
        List<Loan> memberLoans = loansByMember.computeIfAbsent(memberId, k -> new ArrayList<>());
        Set<String> currentlyHeld = openBookIds(memberLoans);
        if (currentlyHeld.contains(bookId)) {
            throw new BookAlreadyBorrowedException(memberId, bookId);
        }
        if (currentlyHeld.size() >= borrowLimit) {
            throw new BorrowLimitExceededException(memberId, borrowLimit);
        }
        if (copiesAvailable.getOrDefault(bookId, 0) == 0) {
            throw new BookNotAvailableException(bookId);
        }
        memberLoans.add(new Loan(memberId, bookId, clock.instant(), null));
        copiesAvailable.merge(bookId, -1, Integer::sum);
    }

    /**
     * Closes the open loan for the given member and book.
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
        List<Loan> memberLoans = loansByMember.getOrDefault(memberId, List.of());
        int idx = openLoanIndex(memberLoans, bookId);
        if (idx < 0) {
            throw new BookNotBorrowedException(memberId, bookId);
        }
        Loan open = memberLoans.get(idx);
        memberLoans.set(idx, new Loan(open.memberId(), open.bookId(), open.borrowedAt(), clock.instant()));
        copiesAvailable.merge(bookId, 1, Integer::sum);
    }

    public synchronized Set<Book> booksBorrowedBy(String memberId) {
        return loansByMember.getOrDefault(memberId, List.of()).stream()
            .filter(Loan::isOpen)
            .map(loan -> catalog.get(loan.bookId()))
            .collect(Collectors.toUnmodifiableSet());
    }

    /**
     * Returns an immutable snapshot of every loan (open and closed) for the
     * given member, in the order they were created.
     */
    public synchronized List<Loan> loanHistoryOf(String memberId) {
        return List.copyOf(loansByMember.getOrDefault(memberId, List.of()));
    }

    private static Set<String> openBookIds(List<Loan> loans) {
        return loans.stream()
            .filter(Loan::isOpen)
            .map(Loan::bookId)
            .collect(Collectors.toSet());
    }

    private static int openLoanIndex(List<Loan> loans, String bookId) {
        for (int i = 0; i < loans.size(); i++) {
            Loan loan = loans.get(i);
            if (loan.isOpen() && loan.bookId().equals(bookId)) {
                return i;
            }
        }
        return -1;
    }

    private static void requireNonBlank(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
    }
}
