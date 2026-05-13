package com.example.springbootpractice.library;

import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.Set;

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

    // --- The tests below describe the borrow behaviour to drive out. ---
    // --- Implement them test-first. They are intentionally left commented. ---
    //
     @Test
     void member_can_borrow_an_available_book() {
         library.addBook(effectiveJava, 2);
         assertThat(library.availableCopies(effectiveJava.id())).isEqualTo(2);
         Optional<Book> book = library.borrowBook(alice.id(), effectiveJava.id());
         assertThat(book.isPresent());
         assertThat(library.availableCopies(effectiveJava.id())).isEqualTo(1);
     }

    //
     @Test
     void member_cannot_borrow_a_book_with_no_available_copies() {
         Optional<Book> book = library.borrowBook(alice.id(), effectiveJava.id());
         assertThat(book.isEmpty());
     }

     @Test
     void member_cannot_borrow_the_same_book_twice() {
         library.addBook(effectiveJava, 2);
         assertThat(library.availableCopies(effectiveJava.id())).isEqualTo(2);
         Optional<Book> book = library.borrowBook(alice.id(), effectiveJava.id());
         assertThat(book.isPresent());
         assertThat(library.availableCopies(effectiveJava.id())).isEqualTo(1);
         Optional<Book> secondTimeBorrow = library.borrowBook(alice.id(), effectiveJava.id());
         assertThat(secondTimeBorrow).isEmpty();
         assertThat(library.availableCopies(effectiveJava.id())).isEqualTo(1);
     }

     @Test
     void returning_a_book_increases_available_copies() {
         library.addBook(effectiveJava, 2);
         assertThat(library.availableCopies(effectiveJava.id())).isEqualTo(2);
         Optional<Book> book = library.borrowBook(alice.id(), effectiveJava.id());
         assertThat(book.isPresent());
         assertThat(library.availableCopies(effectiveJava.id())).isEqualTo(1);
         Optional<Book> returnBookRes = library.returnBook(alice.id(), effectiveJava.id());
         assertThat(returnBookRes).isPresent();
         assertThat(library.availableCopies(effectiveJava.id())).isEqualTo(2);
     }

     @Test
     void member_cannot_return_a_book_they_havent_borrowed() {
         library.addBook(effectiveJava, 2);
         assertThat(library.availableCopies(effectiveJava.id())).isEqualTo(2);
         Optional<Book> returnBookRes = library.returnBook(alice.id(), effectiveJava.id());
         assertThat(returnBookRes).isEmpty();
         assertThat(library.availableCopies(effectiveJava.id())).isEqualTo(2);
     }
     
     @Test
    void memer_cannot_borrow_an_unexisting_book() {
         assertThatThrownBy(() -> library.borrowBook(alice.id(), "B2"))
                 .isInstanceOf(EntityNotFoundException.class);
     }
     @Test
    void showing_a_member_borrow_list() {
         library.addBook(effectiveJava, 2);
         assertThat(library.availableCopies(effectiveJava.id())).isEqualTo(2);
         Book cleanCode = new Book("B2", "Clean Code", "Sam Smith");
         library.addBook(cleanCode, 3);
         assertThat(library.availableCopies(cleanCode.id())).isEqualTo(3);
         library.borrowBook(alice.id(), effectiveJava.id());
         library.borrowBook(alice.id(), cleanCode.id());
         assertThat(library.availableCopies(effectiveJava.id())).isEqualTo(1);
         assertThat(library.availableCopies(cleanCode.id())).isEqualTo(2);
         assertThat(library.booksBorrowedBy(alice.id())).isEqualTo(Set.of(cleanCode.id(), effectiveJava.id()));
     }
}
