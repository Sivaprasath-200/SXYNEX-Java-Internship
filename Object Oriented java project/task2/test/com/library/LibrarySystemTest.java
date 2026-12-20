package com.library;

import com.library.model.Audiobook;
import com.library.model.Book;
import com.library.model.Borrowable;
import com.library.model.Librarian;
import com.library.model.LibraryItem;
import com.library.model.Magazine;
import com.library.model.Member;
import com.library.model.Person;
import com.library.service.LibraryCatalog;

import java.util.List;

/**
 * Self-contained verification suite (no external test framework required)
 * covering Encapsulation, Inheritance, Abstraction, and Polymorphism.
 */
public class LibrarySystemTest {

    private static int passed = 0;

    public static void main(String[] args) {
        testEncapsulationAndValidation();
        testInheritanceHierarchy();
        testAbstractionBorrowLifecycle();
        testPolymorphicLateFeeOverridingAndOverloading();
        testPolymorphicSearchOverloading();
        testMemberBorrowLimitAndNonMemberCheckout();

        System.out.println("All " + passed + " test checks passed successfully!");
    }

    private static void testEncapsulationAndValidation() {
        Book book = new Book(1, "Clean Architecture", 2017, "Robert C. Martin", "978-0134494166", 432);
        assertEquals("Clean Architecture", book.getTitle(), "Getter should return title");
        book.setTitle("  Clean Architecture (Revised)  ");
        assertEquals("Clean Architecture (Revised)", book.getTitle(), "Setter should trim title");

        assertThrows(IllegalArgumentException.class, () -> book.setTitle("   "), "Blank title rejected");
        assertThrows(IllegalArgumentException.class, () -> book.setPageCount(0), "Non-positive page count rejected");
        assertThrows(IllegalArgumentException.class, () -> book.setPublicationYear(1200), "Invalid year rejected");

        Member member = new Member(10, "Jane Doe", "jane@example.com", Member.Tier.STANDARD);
        assertThrows(IllegalArgumentException.class, () -> member.setEmail("invalid-email"), "Invalid email rejected");
        assertThrows(UnsupportedOperationException.class,
                () -> member.getBorrowedItems().add(book),
                "Returned borrowedItems list must be unmodifiable");
    }

    private static void testInheritanceHierarchy() {
        LibraryItem book = new Book(1, "Dune", 1965, "Frank Herbert", "978-0441172719", 688);
        LibraryItem magazine = new Magazine(2, "Nature", 2026, 12, "Springer Nature");
        LibraryItem audiobook = new Audiobook(3, "Project Hail Mary", 2021, "Ray Porter", 970);

        assertTrue(book instanceof Borrowable, "Book inherits Borrowable via LibraryItem");
        assertTrue(magazine instanceof LibraryItem, "Magazine inherits LibraryItem");
        assertTrue(audiobook instanceof LibraryItem, "Audiobook inherits LibraryItem");

        Person member = new Member(1, "Sam", "sam@example.com", Member.Tier.PREMIUM);
        Person librarian = new Librarian(2, "Pat", "pat@library.org", "EMP-1", "Reference");

        assertTrue(member instanceof Person, "Member inherits Person");
        assertTrue(librarian instanceof Person, "Librarian inherits Person");
        assertTrue(member.getRoleDescription().contains("PREMIUM"), "Member overrides getRoleDescription");
        assertTrue(librarian.getRoleDescription().contains("EMP-1"), "Librarian overrides getRoleDescription");
    }

    private static void testAbstractionBorrowLifecycle() {
        LibraryCatalog catalog = new LibraryCatalog();
        Book book = new Book(101, "Refactoring", 2018, "Martin Fowler", "978-0134757599", 448);
        Member alice = new Member(1, "Alice", "alice@example.com", Member.Tier.STANDARD);
        catalog.addItem(book);
        catalog.registerPerson(alice);

        assertTrue(book.isAvailable(), "Item starts available");
        catalog.checkoutItem(101, 1);
        assertTrue(!book.isAvailable(), "Item is unavailable after checkout");
        assertEquals(1, alice.getBorrowedItems().size(), "Member tracks borrowed item");

        assertThrows(IllegalStateException.class, () -> catalog.checkoutItem(101, 1),
                "Cannot checkout an already checked-out item");

        double fee = catalog.returnItem(101, 0);
        assertClose(0.0, fee, "On-time return has zero fee");
        assertTrue(book.isAvailable(), "Item is available again after return");
        assertEquals(0, alice.getBorrowedItems().size(), "Member list cleared after return");

        assertThrows(IllegalStateException.class, book::returnItem,
                "Cannot return an item that is not checked out");
    }

    private static void testPolymorphicLateFeeOverridingAndOverloading() {
        LibraryItem book = new Book(1, "Java Concurrency", 2006, "Brian Goetz", "978-0321349606", 384);
        LibraryItem magazine = new Magazine(2, "Wired", 2026, 9, "Conde Nast");
        LibraryItem audiobook = new Audiobook(3, "The Pragmatic Programmer", 2019, "Anna", 600);

        // Overriding: each subclass computes different fee for 10 days late
        assertClose(5.00, book.calculateLateFee(10), "Book: 10 * 0.50 = 5.00");
        assertClose(7.50, magazine.calculateLateFee(10), "Magazine: 10 * 0.75 = 7.50");
        assertClose(15.00, magazine.calculateLateFee(30), "Magazine capped at 15.00");
        assertClose(13.50, audiobook.calculateLateFee(10), "Audiobook: 1.00 + 10 * 1.25 = 13.50");
        assertClose(0.0, audiobook.calculateLateFee(0), "Non-positive days late yields 0.00");

        // Overloading: calculateLateFee(daysLate, Member) applies 50% discount for PREMIUM
        Member standard = new Member(1, "Std", "std@example.com", Member.Tier.STANDARD);
        Member premium = new Member(2, "Prem", "prem@example.com", Member.Tier.PREMIUM);
        assertClose(5.00, book.calculateLateFee(10, standard), "Standard member pays full fee");
        assertClose(2.50, book.calculateLateFee(10, premium), "Premium member gets 50% discount");
    }

    private static void testPolymorphicSearchOverloading() {
        LibraryCatalog catalog = new LibraryCatalog();
        catalog.addItem(new Book(1, "Java Fundamentals", 2020, "Author A", "111", 300));
        catalog.addItem(new Magazine(2, "Java Magazine", 2026, 5, "Oracle"));
        catalog.addItem(new Audiobook(3, "Python Audio", 2023, "Narrator B", 400));

        assertTrue(catalog.search(2).isPresent(), "search(int) finds item by ID");
        assertTrue(catalog.search(999).isEmpty(), "search(int) returns empty when missing");

        List<LibraryItem> javaItems = catalog.search("java");
        assertEquals(2, javaItems.size(), "search(String) finds Book and Magazine matching keyword");

        List<Book> javaBooks = catalog.search("java", Book.class);
        assertEquals(1, javaBooks.size(), "search(String, Class) filters by subtype");
        assertEquals("Java Fundamentals", javaBooks.get(0).getTitle(), "Matched book title");
    }

    private static void testMemberBorrowLimitAndNonMemberCheckout() {
        LibraryCatalog catalog = new LibraryCatalog();
        Member standard = new Member(1, "Limited", "lim@example.com", Member.Tier.STANDARD);
        Librarian librarian = new Librarian(2, "Staff", "staff@library.org", "EMP-2", "Circulation");
        catalog.registerPerson(standard);
        catalog.registerPerson(librarian);

        for (int i = 1; i <= 4; i++) {
            catalog.addItem(new Book(i, "Book " + i, 2020, "Author", "ISBN-" + i, 100));
        }

        catalog.checkoutItem(1, 1);
        catalog.checkoutItem(2, 1);
        catalog.checkoutItem(3, 1);
        assertThrows(IllegalStateException.class, () -> catalog.checkoutItem(4, 1),
                "Standard member cannot exceed borrow limit of 3");

        assertThrows(IllegalArgumentException.class, () -> catalog.checkoutItem(4, 2),
                "Librarian cannot checkout as a Member");
    }

    private static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError("Assertion failed: " + message);
        }
        passed++;
    }

    private static void assertEquals(Object expected, Object actual, String message) {
        if (expected == null ? actual != null : !expected.equals(actual)) {
            throw new AssertionError(message + " | Expected: " + expected + ", Actual: " + actual);
        }
        passed++;
    }

    private static void assertClose(double expected, double actual, String message) {
        if (Math.abs(expected - actual) > 1e-6) {
            throw new AssertionError(message + " | Expected: " + expected + ", Actual: " + actual);
        }
        passed++;
    }

    private static void assertThrows(Class<? extends Throwable> expectedType, Runnable action, String message) {
        try {
            action.run();
        } catch (Throwable ex) {
            if (expectedType.isInstance(ex)) {
                passed++;
                return;
            }
            throw new AssertionError(message + " | Expected " + expectedType.getSimpleName()
                    + " but caught " + ex.getClass().getSimpleName());
        }
        throw new AssertionError(message + " | Expected " + expectedType.getSimpleName() + " but nothing was thrown");
    }
}
