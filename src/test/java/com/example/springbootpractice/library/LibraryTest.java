package com.example.springbootpractice.library;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LibraryTest {

    private Library library;
    private Book effectiveJava;
    private Book cleanCode;
    private Member alice;
    private Member bob;

    @BeforeEach
    void setUp() {
        library = new Library();
        effectiveJava = new Book("B1", "Effective Java", "Joshua Bloch");
        cleanCode = new Book("B2", "Clean Code", "Robert Martin");
        alice = new Member("M1", "Alice");
        bob = new Member("M2", "Bob");
    }

    // --- Catalog ---

    @Test
    void newly_added_book_appears_in_catalog_with_expected_copies() {
        library.addBook(effectiveJava, 2);

        assertThat(library.listBooks()).containsExactly(effectiveJava);
        assertThat(library.availableCopies(effectiveJava.id())).isEqualTo(2);
    }

    @Test
    void adding_more_copies_of_existing_book_increases_available_count() {
        library.addBook(effectiveJava, 2);
        library.addBook(effectiveJava, 3);

        assertThat(library.availableCopies(effectiveJava.id())).isEqualTo(5);
    }

    @Test
    void adding_a_book_with_zero_or_negative_copies_is_rejected() {
        assertThatThrownBy(() -> library.addBook(effectiveJava, 0))
            .isInstanceOf(IllegalArgumentException.class);
    }

    // --- Borrow ---

    @Test
    void member_can_borrow_an_available_book() {
        library.addBook(effectiveJava, 2);

        library.borrowBook(alice.id(), effectiveJava.id());

        assertThat(library.availableCopies(effectiveJava.id())).isEqualTo(1);
        assertThat(library.booksBorrowedBy(alice.id())).containsExactly(effectiveJava);
    }

    @Test
    void borrowing_a_book_that_is_not_in_the_catalog_throws() {
        assertThatThrownBy(() -> library.borrowBook(alice.id(), "unknown"))
            .isInstanceOf(BookNotFoundException.class);
    }

    @Test
    void borrowing_a_book_with_no_available_copies_throws() {
        library.addBook(effectiveJava, 1);
        library.borrowBook(alice.id(), effectiveJava.id());

        assertThatThrownBy(() -> library.borrowBook(bob.id(), effectiveJava.id()))
            .isInstanceOf(BookNotAvailableException.class);
    }

    @Test
    void member_cannot_borrow_the_same_book_twice() {
        library.addBook(effectiveJava, 2);
        library.borrowBook(alice.id(), effectiveJava.id());

        assertThatThrownBy(() -> library.borrowBook(alice.id(), effectiveJava.id()))
            .isInstanceOf(BookAlreadyBorrowedException.class);
        assertThat(library.availableCopies(effectiveJava.id())).isEqualTo(1);
    }

    // --- Return ---

    @Test
    void returning_a_book_increases_available_copies() {
        library.addBook(effectiveJava, 2);
        library.borrowBook(alice.id(), effectiveJava.id());

        library.returnBook(alice.id(), effectiveJava.id());

        assertThat(library.availableCopies(effectiveJava.id())).isEqualTo(2);
        assertThat(library.booksBorrowedBy(alice.id())).isEmpty();
    }

    @Test
    void returning_a_book_the_member_has_not_borrowed_throws() {
        library.addBook(effectiveJava, 2);

        assertThatThrownBy(() -> library.returnBook(alice.id(), effectiveJava.id()))
            .isInstanceOf(BookNotBorrowedException.class);
        assertThat(library.availableCopies(effectiveJava.id())).isEqualTo(2);
    }

    @Test
    void returning_a_book_that_is_not_in_the_catalog_throws() {
        assertThatThrownBy(() -> library.returnBook(alice.id(), "unknown"))
            .isInstanceOf(BookNotFoundException.class);
    }

    // --- booksBorrowedBy ---

    @Test
    void books_borrowed_by_member_lists_all_current_loans() {
        library.addBook(effectiveJava, 2);
        library.addBook(cleanCode, 3);
        library.borrowBook(alice.id(), effectiveJava.id());
        library.borrowBook(alice.id(), cleanCode.id());

        assertThat(library.booksBorrowedBy(alice.id()))
            .containsExactlyInAnyOrder(effectiveJava, cleanCode);
    }

    @Test
    void books_borrowed_by_unknown_member_is_empty() {
        assertThat(library.booksBorrowedBy("nobody")).isEmpty();
    }

    @Test
    void books_borrowed_by_member_does_not_expose_internal_state() {
        library.addBook(effectiveJava, 1);
        library.borrowBook(alice.id(), effectiveJava.id());

        assertThatThrownBy(() -> library.booksBorrowedBy(alice.id()).clear())
            .isInstanceOf(UnsupportedOperationException.class);
    }

    // --- Borrow limit ---

    @Test
    void member_cannot_borrow_more_books_than_the_limit_allows() {
        Book b1 = new Book("B1", "Book One", "Author One");
        Book b2 = new Book("B2", "Book Two", "Author Two");
        Book b3 = new Book("B3", "Book Three", "Author Three");
        Book b4 = new Book("B4", "Book Four", "Author Four");
        library.addBook(b1, 1);
        library.addBook(b2, 1);
        library.addBook(b3, 1);
        library.addBook(b4, 1);
        library.borrowBook(alice.id(), b1.id());
        library.borrowBook(alice.id(), b2.id());
        library.borrowBook(alice.id(), b3.id());

        assertThatThrownBy(() -> library.borrowBook(alice.id(), b4.id()))
            .isInstanceOf(BorrowLimitExceededException.class);

        assertThat(library.booksBorrowedBy(alice.id())).containsExactlyInAnyOrder(b1, b2, b3);
        assertThat(library.availableCopies(b4.id())).isEqualTo(1);
    }

    @Test
    void after_returning_a_book_a_member_at_the_limit_can_borrow_again() {
        Book b1 = new Book("B1", "Book One", "Author One");
        Book b2 = new Book("B2", "Book Two", "Author Two");
        Book b3 = new Book("B3", "Book Three", "Author Three");
        Book b4 = new Book("B4", "Book Four", "Author Four");
        library.addBook(b1, 1);
        library.addBook(b2, 1);
        library.addBook(b3, 1);
        library.addBook(b4, 1);
        library.borrowBook(alice.id(), b1.id());
        library.borrowBook(alice.id(), b2.id());
        library.borrowBook(alice.id(), b3.id());
        library.returnBook(alice.id(), b1.id());

        library.borrowBook(alice.id(), b4.id());

        assertThat(library.booksBorrowedBy(alice.id())).containsExactlyInAnyOrder(b2, b3, b4);
    }

    @Test
    void borrow_limit_is_applied_per_member_not_globally() {
        Library smallLibrary = new Library(1);
        smallLibrary.addBook(effectiveJava, 1);
        smallLibrary.addBook(cleanCode, 1);
        smallLibrary.borrowBook(alice.id(), effectiveJava.id());

        smallLibrary.borrowBook(bob.id(), cleanCode.id());

        assertThat(smallLibrary.booksBorrowedBy(alice.id())).containsExactly(effectiveJava);
        assertThat(smallLibrary.booksBorrowedBy(bob.id())).containsExactly(cleanCode);
    }

    @Test
    void library_with_non_positive_borrow_limit_is_rejected() {
        assertThatThrownBy(() -> new Library(0))
            .isInstanceOf(IllegalArgumentException.class);
    }

    // --- Loan history ---

    @Test
    void borrowing_a_book_records_an_open_loan_at_the_clock_timestamp() {
        Instant t0 = Instant.parse("2026-05-14T10:00:00Z");
        MutableClock clock = new MutableClock(t0);
        Library lib = new Library(3, clock);
        lib.addBook(effectiveJava, 1);

        lib.borrowBook(alice.id(), effectiveJava.id());

        assertThat(lib.loanHistoryOf(alice.id()))
            .singleElement()
            .satisfies(loan -> {
                assertThat(loan.memberId()).isEqualTo(alice.id());
                assertThat(loan.bookId()).isEqualTo(effectiveJava.id());
                assertThat(loan.borrowedAt()).isEqualTo(t0);
                assertThat(loan.returnedAt()).isNull();
                assertThat(loan.isOpen()).isTrue();
            });
    }

    @Test
    void returning_a_book_closes_the_loan_at_the_clock_timestamp() {
        Instant t0 = Instant.parse("2026-05-14T10:00:00Z");
        Duration loanDuration = Duration.ofHours(48);
        MutableClock clock = new MutableClock(t0);
        Library lib = new Library(3, clock);
        lib.addBook(effectiveJava, 1);
        lib.borrowBook(alice.id(), effectiveJava.id());
        clock.advance(loanDuration);

        lib.returnBook(alice.id(), effectiveJava.id());

        assertThat(lib.loanHistoryOf(alice.id()))
            .singleElement()
            .satisfies(loan -> {
                assertThat(loan.borrowedAt()).isEqualTo(t0);
                assertThat(loan.returnedAt()).isEqualTo(t0.plus(loanDuration));
                assertThat(loan.memberId()).isEqualTo(alice.id());
                assertThat(loan.isOpen()).isFalse();
            });
    }

    @Test
    void loan_history_preserves_borrow_order_across_multiple_cycles() {
        Instant t0 = Instant.parse("2026-05-14T10:00:00Z");
        MutableClock clock = new MutableClock(t0);
        Library lib = new Library(3, clock);
        lib.addBook(effectiveJava, 1);
        lib.addBook(cleanCode, 1);

        lib.borrowBook(alice.id(), effectiveJava.id());
        clock.advance(Duration.ofHours(1));
        lib.returnBook(alice.id(), effectiveJava.id());
        clock.advance(Duration.ofHours(1));
        lib.borrowBook(alice.id(), cleanCode.id());
        clock.advance(Duration.ofHours(1));
        lib.borrowBook(alice.id(), effectiveJava.id());

        List<Loan> history = lib.loanHistoryOf(alice.id());

        assertThat(history).hasSize(3);
        assertThat(history.get(0).bookId()).isEqualTo(effectiveJava.id());
        assertThat(history.get(0).isOpen()).isFalse();
        assertThat(history.get(1).bookId()).isEqualTo(cleanCode.id());
        assertThat(history.get(1).isOpen()).isTrue();
        assertThat(history.get(2).bookId()).isEqualTo(effectiveJava.id());
        assertThat(history.get(2).isOpen()).isTrue();
    }

    @Test
    void loan_history_of_unknown_member_is_empty() {
        assertThat(library.loanHistoryOf("nobody")).isEmpty();
    }

    @Test
    void loan_history_is_an_immutable_snapshot() {
        library.addBook(effectiveJava, 1);
        library.borrowBook(alice.id(), effectiveJava.id());

        List<Loan> snapshot = library.loanHistoryOf(alice.id());

        assertThatThrownBy(() -> snapshot.add(null))
            .isInstanceOf(UnsupportedOperationException.class);
    }

    // --- Concurrency ---

    @Test
    void library_is_safe_under_concurrent_borrow_and_return() throws Exception {
        int copies = 5;
        int members = 20;
        int iterationsPerMember = 200;
        Book hotBook = new Book("HOT", "Hot Book", "Popular Author");
        Library lib = new Library();
        lib.addBook(hotBook, copies);

        ExecutorService pool = Executors.newFixedThreadPool(members);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Integer>> futures = new ArrayList<>();

        for (int i = 0; i < members; i++) {
            final String memberId = "M" + i;
            futures.add(pool.submit(() -> {
                start.await();
                int succeeded = 0;
                for (int j = 0; j < iterationsPerMember; j++) {
                    try {
                        lib.borrowBook(memberId, hotBook.id());
                        succeeded++;
                        lib.returnBook(memberId, hotBook.id());
                    } catch (BookNotAvailableException expected) {
                        // contention: all copies were out — retry next loop
                    }
                }
                return succeeded;
            }));
        }

        start.countDown();
        pool.shutdown();
        boolean terminated = pool.awaitTermination(30, TimeUnit.SECONDS);
        assertThat(terminated).as("worker pool should finish in time").isTrue();

        int totalSuccessfulBorrows = 0;
        for (Future<Integer> future : futures) {
            totalSuccessfulBorrows += future.get();
        }

        // Invariants after all borrow/return cycles
        assertThat(lib.availableCopies(hotBook.id()))
            .as("all copies should be back in stock")
            .isEqualTo(copies);

        int totalClosedLoans = 0;
        for (int i = 0; i < members; i++) {
            String memberId = "M" + i;
            assertThat(lib.booksBorrowedBy(memberId))
                .as("no member should still be holding the book")
                .isEmpty();
            List<Loan> history = lib.loanHistoryOf(memberId);
            assertThat(history)
                .as("every loan for %s should be closed", memberId)
                .noneMatch(Loan::isOpen);
            totalClosedLoans += history.size();
        }

        assertThat(totalClosedLoans)
            .as("loan history should match successful borrow count")
            .isEqualTo(totalSuccessfulBorrows);
    }

    private static final class MutableClock extends Clock {
        private Instant now;

        MutableClock(Instant now) {
            this.now = now;
        }

        void advance(Duration duration) {
            this.now = this.now.plus(duration);
        }

        @Override
        public Instant instant() {
            return now;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }
    }
}
