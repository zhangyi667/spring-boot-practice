package com.example.springbootpractice.library;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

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
}
