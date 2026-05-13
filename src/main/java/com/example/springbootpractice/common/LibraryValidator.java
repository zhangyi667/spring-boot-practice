package com.example.springbootpractice.common;

import com.example.springbootpractice.library.Book;
import jakarta.persistence.EntityNotFoundException;

import java.util.Map;
import java.util.Set;

public class LibraryValidator {

    public static boolean validateBorrowAction(String memberId, String bookId, Map<String, Book> catalog, int availableCopies, Map<String, Set<String>> borrowRecord) {
        //        A book with no available copies cannot be borrowed. Decide and justify how to signal this
        if (!catalog.containsKey(bookId)) {
            throw new EntityNotFoundException(String.format("Book %s is not found in the catalog", bookId));
        }
        if (availableCopies == 0 || borrowRecord.getOrDefault(memberId, Set.of()).contains(bookId)) {
            return false;
        }
        return true;
    }

    public static boolean validateReturnAction(String memberId, String bookId, Map<String, Book> catalog, int availableCopies, Map<String, Set<String>> borrowRecord) {
        // you can't return a book that's not in your list
        if ( !catalog.containsKey(bookId) || !borrowRecord.getOrDefault(memberId, Set.of()).contains(bookId)) {
            return false;
        }
        return true;
    }
}
