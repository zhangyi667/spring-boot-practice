# Library System — Live Coding Challenge

Welcome. This exercise is a paired-programming coding challenge for the **Senior Java Engineer / Tech Lead** role on the NatWest retail banking platform team. We have deliberately picked a domain with no banking complexity so that you can focus on **how** you write and test code rather than on domain modelling.

**Time:** 45–60 minutes. You will not be expected to finish every stretch goal. We care more about *how* you work than *how far* you get.

---

## What we are looking for

This is a paired-programming session — please **think out loud**. We are evaluating, in order of importance:

1. **Test-Driven Development.** We expect you to write a failing test first, watch it fail, write the minimum code to make it pass, then refactor. Small, frequent, named-by-behaviour tests.
2. **Code quality.** Readable names, small focused methods, no premature abstraction, clear separation of concerns, well-modelled error cases.
3. **Java fundamentals.** Idiomatic modern Java (21). Records, immutability, `Optional`, exceptions, collections — chosen deliberately.
4. **Communication.** Asking clarifying questions, narrating trade-offs, accepting and acting on feedback.

What we are **not** scoring you on:
- Speed of typing.
- Whether you remember every API exactly — feel free to look things up.
- Finishing every stretch goal.
- Production concerns (persistence, transactions, web layer) unless you reach the stretch goals.

---

## Scenario

You are extending an in-memory **library system**. The starter code already supports:

- Adding a book to the catalog (with a number of copies).
- Listing books in the catalog.
- Querying how many copies of a book are currently available.

You will add the **borrowing** behaviour, driven by tests.

The domain types are intentionally simple:

```
Book   = (id, title, author)
Member = (id, name)
Library is the service that owns the catalog and lending state.
```

There is **no database, no HTTP layer, no Spring context** required for the core exercise. The Spring Boot scaffolding is present so you can extend it later if you want (see *Stretch goals*), but the main work is plain Java + JUnit.

---

## Where to start

```
src/main/java/com/example/springbootpractice/library/
    Book.java       — record (id, title, author), with validation
    Member.java     — record (id, name), with validation
    Library.java    — has addBook / listBooks / availableCopies. TODOs for the rest.

src/test/java/com/example/springbootpractice/library/
    LibraryTest.java — passing tests for the existing behaviour, plus
                       commented-out test names describing the borrow behaviour
                       you'll drive out.
```

Run the tests:

```bash
./gradlew test
```

---

## Core requirements (must-have)

Drive each of these out with one or more tests. Order is up to you — pick the smallest next step.

1. **A member can borrow an available book.**
   `library.borrowBook(memberId, bookId)` records that the member has borrowed the book.

2. **Borrowing decreases the number of available copies.**
   `availableCopies(bookId)` drops by one after a successful borrow.

3. **A book with no available copies cannot be borrowed.**
   Decide and justify how to signal this — exception? `Optional`? boolean? a result type?

4. **A book that does not exist in the catalog cannot be borrowed.**
   Same modelling question as above.

5. **The same member cannot borrow the same book twice at the same time.**
   They must return it first.

6. **A member can return a book they have borrowed.**
   `library.returnBook(memberId, bookId)` increases available copies by one.

7. **You can list the books currently borrowed by a member.**
   `library.booksBorrowedBy(memberId)` returns the books they hold.

---

## Stretch goals (only if you have time)

Pick whichever interests you — these are signals for the conversation, not requirements.

- **Borrowing limit.** A member can hold at most 3 books at once. Adding the 4th borrow fails. Drive out with tests.
- **Loan records.** Track the timestamp of each borrow / return; expose loan history per member. Use `Clock` (not `LocalDateTime.now()` directly) so the tests can control time.
- **Concurrency.** Make `Library` safe to call from multiple threads. Write a test that exercises it.
- **Web layer.** Expose `POST /loans` over Spring MVC. Add a `@WebMvcTest`.
- **Persistence.** Move the in-memory state to JPA + the H2 database already wired up. Add a `@DataJpaTest`.

---

## Ground rules

- **Test first.** If you write a feature without writing the test first, expect us to ask you to delete it and try again.
- **Small steps.** Red → green → refactor. We would rather see ten tiny commits than one big "done" commit.
- **Ask questions.** If a requirement is ambiguous, ask. The way you handle ambiguity is part of the signal.
- **Refactor freely.** Once a test is green you can change anything — including the structure we gave you in `Library.java`. Records can become classes, the field types can change, you can split files. The starter is a starting point, not a finished design.
- **No internet for AI assistants.** Standard library docs, JUnit / AssertJ docs, and Spring docs are fine.

Good luck — have fun with it.
