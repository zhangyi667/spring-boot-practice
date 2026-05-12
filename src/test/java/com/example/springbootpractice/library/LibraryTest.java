package com.example.springbootpractice.library;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LibraryTest {

    private Library library;
    private Book effectiveJava;
    private Member alice;

    @BeforeEach
    void setUp() {
        library = new Library();
        effectiveJava = new Book("B1", "Effective Java", "Joshua Bloch");
        alice = new Member("M1", "Alice");
    }

    @Test
    void newly_added_book_appears_in_catalog_with_expected_copies() {
        library.addBook(effectiveJava, 2);

        assertThat(library.listBooks()).containsExactly(effectiveJava);
        assertThat(library.availableCopies("B1")).isEqualTo(2);
    }

    @Test
    void adding_more_copies_of_existing_book_increases_available_count() {
        library.addBook(effectiveJava, 2);
        library.addBook(effectiveJava, 3);

        assertThat(library.availableCopies("B1")).isEqualTo(5);
    }

    @Test
    void adding_a_book_with_zero_or_negative_copies_is_rejected() {
        assertThatThrownBy(() -> library.addBook(effectiveJava, 0))
            .isInstanceOf(IllegalArgumentException.class);
    }

    // --- The tests below describe the borrow behaviour to drive out. ---
    // --- Implement them test-first. They are intentionally left commented. ---
    //
    // @Test
    // void member_can_borrow_an_available_book() { ... }
    //
    // @Test
    // void borrowing_decreases_available_copies() { ... }
    //
    // @Test
    // void member_cannot_borrow_a_book_with_no_available_copies() { ... }
    //
    // @Test
    // void member_cannot_borrow_the_same_book_twice() { ... }
    //
    // @Test
    // void returning_a_book_increases_available_copies() { ... }
}
