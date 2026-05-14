package com.example.springbootpractice.library;

import java.time.Instant;
import java.util.Objects;

/**
 * A single borrow / return cycle.
 *
 * <p>{@code returnedAt} is {@code null} while the loan is open and set to the
 * return timestamp once the book is returned. Use {@link #isOpen()} to test.
 */
public record Loan(String memberId, String bookId, Instant borrowedAt, Instant returnedAt) {

    public Loan {
        Objects.requireNonNull(memberId, "memberId");
        Objects.requireNonNull(bookId, "bookId");
        Objects.requireNonNull(borrowedAt, "borrowedAt");
    }

    public boolean isOpen() {
        return returnedAt == null;
    }
}
