package com.swynex.library.ui;

import com.swynex.library.exception.BusinessRuleException;
import com.swynex.library.exception.DatabaseException;
import com.swynex.library.exception.ValidationException;
import com.swynex.library.model.BookItem;
import com.swynex.library.model.BorrowRecord;
import com.swynex.library.model.LibraryMember;
import com.swynex.library.service.LibraryService;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Scanner;

/**
 * Interactive console interface for Member Management, Catalog Management,
 * and Circulation &amp; Reports.
 */
public class ConsoleMenu {

    private final LibraryService libraryService;
    private final Scanner scanner;

    public ConsoleMenu(LibraryService libraryService, Scanner scanner) {
        this.libraryService = libraryService;
        this.scanner = scanner;
    }

    public void start() {
        printBanner();
        boolean running = true;
        while (running) {
            printMainMenu();
            String choice = prompt("Select an option");
            switch (choice) {
                case "1" -> handleMemberMenu();
                case "2" -> handleCatalogMenu();
                case "3" -> handleCirculationMenu();
                case "0" -> {
                    System.out.println("\nExiting SWYNEX Campus Library System. Goodbye!");
                    running = false;
                }
                default -> System.out.println("[INPUT ERROR] Invalid menu choice. Please select 0-3.");
            }
        }
    }

    private void printBanner() {
        System.out.println("=================================================================");
        System.out.println("  SWYNEX Smart Campus & Library Resource Management System");
        System.out.println("  Java 17 + PostgreSQL JDBC | OOP + ACID Transactions");
        System.out.println("=================================================================");
    }

    private void printMainMenu() {
        System.out.println("\n--- MAIN MENU ---");
        System.out.println("1. Member Management");
        System.out.println("2. Catalog Management");
        System.out.println("3. Circulation & Reports");
        System.out.println("0. Exit");
    }

    // -------------------------------------------------------------------------
    // Member Management Submenu
    // -------------------------------------------------------------------------

    private void handleMemberMenu() {
        boolean back = false;
        while (!back) {
            System.out.println("\n--- MEMBER MANAGEMENT ---");
            System.out.println("1. Register Student / Faculty Member");
            System.out.println("2. List All Members");
            System.out.println("3. Search Members (ID / Name / Email)");
            System.out.println("4. Update Member Contact Info");
            System.out.println("5. Deactivate Member");
            System.out.println("6. Delete Member");
            System.out.println("0. Back to Main Menu");

            String choice = prompt("Select an option");
            try {
                switch (choice) {
                    case "1" -> registerMember();
                    case "2" -> listAllMembers();
                    case "3" -> searchMembers();
                    case "4" -> updateMemberContact();
                    case "5" -> deactivateMember();
                    case "6" -> deleteMember();
                    case "0" -> back = true;
                    default -> System.out.println("[INPUT ERROR] Invalid option. Choose 0-6.");
                }
            } catch (ValidationException ex) {
                System.out.println("[VALIDATION ERROR] " + ex.getMessage());
            } catch (BusinessRuleException ex) {
                System.out.println("[BUSINESS RULE ERROR] " + ex.getMessage());
            } catch (DatabaseException ex) {
                System.out.println(ex.getMessage());
            }
        }
    }

    private void registerMember() throws ValidationException, DatabaseException {
        String name = prompt("Full Name");
        String email = prompt("Email");
        String phone = prompt("10-Digit Phone");
        String type = prompt("Member Type (STUDENT / FACULTY)");
        LibraryMember saved = libraryService.registerMember(name, email, phone, type);
        System.out.println("[SUCCESS] Registered member: " + saved.getSummary());
    }

    private void listAllMembers() throws DatabaseException {
        List<LibraryMember> members = libraryService.listAllMembers();
        if (members.isEmpty()) {
            System.out.println("No members registered.");
            return;
        }
        System.out.println("\nRegistered Members (" + members.size() + "):");
        members.forEach(m -> System.out.println("  " + m.getSummary()));
    }

    private void searchMembers() throws ValidationException, DatabaseException {
        String query = prompt("Enter Member ID, Name, or Email keyword");
        List<LibraryMember> results = libraryService.searchMembers(query);
        if (results.isEmpty()) {
            System.out.println("No matching members found.");
            return;
        }
        System.out.println("\nMatching Members (" + results.size() + "):");
        results.forEach(m -> System.out.println("  " + m.getSummary()));
    }

    private void updateMemberContact() throws ValidationException, BusinessRuleException, DatabaseException {
        Long id = promptLong("Member ID");
        String email = prompt("New Email");
        String phone = prompt("New 10-Digit Phone");
        LibraryMember updated = libraryService.updateMemberContact(id, email, phone);
        System.out.println("[SUCCESS] Updated member: " + updated.getSummary());
    }

    private void deactivateMember() throws ValidationException, BusinessRuleException, DatabaseException {
        Long id = promptLong("Member ID to deactivate");
        libraryService.deactivateMember(id);
        System.out.println("[SUCCESS] Member #" + id + " marked inactive.");
    }

    private void deleteMember() throws ValidationException, BusinessRuleException, DatabaseException {
        Long id = promptLong("Member ID to delete");
        libraryService.deleteMember(id);
        System.out.println("[SUCCESS] Member #" + id + " deleted.");
    }

    // -------------------------------------------------------------------------
    // Catalog Management Submenu
    // -------------------------------------------------------------------------

    private void handleCatalogMenu() {
        boolean back = false;
        while (!back) {
            System.out.println("\n--- CATALOG MANAGEMENT ---");
            System.out.println("1. Add Physical / Reference Book");
            System.out.println("2. Browse Full Catalog");
            System.out.println("3. Search Catalog (Title / Author / ISBN)");
            System.out.println("4. Update Book Copy Count");
            System.out.println("5. Remove Book");
            System.out.println("0. Back to Main Menu");

            String choice = prompt("Select an option");
            try {
                switch (choice) {
                    case "1" -> addBook();
                    case "2" -> listAllBooks();
                    case "3" -> searchBooks();
                    case "4" -> updateBookCopies();
                    case "5" -> removeBook();
                    case "0" -> back = true;
                    default -> System.out.println("[INPUT ERROR] Invalid option. Choose 0-5.");
                }
            } catch (ValidationException ex) {
                System.out.println("[VALIDATION ERROR] " + ex.getMessage());
            } catch (BusinessRuleException ex) {
                System.out.println("[BUSINESS RULE ERROR] " + ex.getMessage());
            } catch (DatabaseException ex) {
                System.out.println(ex.getMessage());
            }
        }
    }

    private void addBook() throws ValidationException, DatabaseException {
        String isbn = prompt("ISBN-10 or ISBN-13");
        String title = prompt("Title");
        String author = prompt("Author");
        String category = prompt("Category");
        String type = prompt("Item Type (PHYSICAL / REFERENCE)");
        int copies = promptInt("Total Copies");
        String shelf = prompt("Shelf Location (e.g., CS-A1-01)");

        BookItem saved = libraryService.addBook(isbn, title, author, category, type, copies, shelf);
        System.out.println("[SUCCESS] Added to catalog: " + saved.getSummary());
    }

    private void listAllBooks() throws DatabaseException {
        List<BookItem> books = libraryService.listAllBooks();
        if (books.isEmpty()) {
            System.out.println("Catalog is currently empty.");
            return;
        }
        System.out.println("\nLibrary Catalog (" + books.size() + "):");
        books.forEach(b -> System.out.println("  " + b.getSummary()));
    }

    private void searchBooks() throws ValidationException, DatabaseException {
        String keyword = prompt("Enter Title, Author, or ISBN keyword");
        List<BookItem> results = libraryService.searchBooks(keyword);
        if (results.isEmpty()) {
            System.out.println("No books matched your search.");
            return;
        }
        System.out.println("\nCatalog Matches (" + results.size() + "):");
        results.forEach(b -> System.out.println("  " + b.getSummary()));
    }

    private void updateBookCopies() throws ValidationException, BusinessRuleException, DatabaseException {
        Long bookId = promptLong("Book ID");
        int newTotal = promptInt("New Total Copies");
        BookItem updated = libraryService.updateBookCopies(bookId, newTotal);
        System.out.println("[SUCCESS] Updated copy counts: " + updated.getSummary());
    }

    private void removeBook() throws ValidationException, BusinessRuleException, DatabaseException {
        Long bookId = promptLong("Book ID to remove");
        libraryService.removeBook(bookId);
        System.out.println("[SUCCESS] Book #" + bookId + " removed from catalog.");
    }

    // -------------------------------------------------------------------------
    // Circulation & Reports Submenu
    // -------------------------------------------------------------------------

    private void handleCirculationMenu() {
        boolean back = false;
        while (!back) {
            System.out.println("\n--- CIRCULATION & REPORTS ---");
            System.out.println("1. Issue Book");
            System.out.println("2. Return Book (Auto Overdue Fine)");
            System.out.println("3. View Active Loans");
            System.out.println("4. View Overdue Loans Report");
            System.out.println("5. Check Member Borrowing History");
            System.out.println("0. Back to Main Menu");

            String choice = prompt("Select an option");
            try {
                switch (choice) {
                    case "1" -> issueBook();
                    case "2" -> returnBook();
                    case "3" -> viewActiveLoans();
                    case "4" -> viewOverdueReport();
                    case "5" -> viewMemberHistory();
                    case "0" -> back = true;
                    default -> System.out.println("[INPUT ERROR] Invalid option. Choose 0-5.");
                }
            } catch (ValidationException ex) {
                System.out.println("[VALIDATION ERROR] " + ex.getMessage());
            } catch (BusinessRuleException ex) {
                System.out.println("[BUSINESS RULE ERROR] " + ex.getMessage());
            } catch (DatabaseException ex) {
                System.out.println(ex.getMessage());
            }
        }
    }

    private void issueBook() throws ValidationException, BusinessRuleException, DatabaseException {
        Long memberId = promptLong("Member ID");
        Long bookId = promptLong("Book ID");
        LocalDate issueDate = promptOptionalDate("Issue Date (YYYY-MM-DD, blank for today)");
        BorrowRecord record = libraryService.issueBook(memberId, bookId, issueDate);
        System.out.println("[SUCCESS] Book issued: " + record.getSummary());
    }

    private void returnBook() throws ValidationException, BusinessRuleException, DatabaseException {
        Long recordId = promptLong("Borrow Record ID");
        LocalDate returnDate = promptOptionalDate("Return Date (YYYY-MM-DD, blank for today)");
        BorrowRecord returned = libraryService.returnBook(recordId, returnDate);
        System.out.println("[SUCCESS] Book returned: " + returned.getSummary());
    }

    private void viewActiveLoans() throws DatabaseException {
        List<BorrowRecord> loans = libraryService.getActiveLoans();
        if (loans.isEmpty()) {
            System.out.println("No active or overdue loans right now.");
            return;
        }
        System.out.println("\nActive & Overdue Loans (" + loans.size() + "):");
        loans.forEach(r -> System.out.println("  " + r.getSummary()));
    }

    private void viewOverdueReport() throws ValidationException, DatabaseException {
        LocalDate asOfDate = promptOptionalDate("Evaluate overdue as of date (YYYY-MM-DD, blank for today)");
        List<BorrowRecord> overdue = libraryService.getOverdueLoansReport(asOfDate);
        if (overdue.isEmpty()) {
            System.out.println("No overdue loans as of " + asOfDate + ".");
            return;
        }
        System.out.println("\nOverdue Loans Report as of " + asOfDate + " (" + overdue.size() + "):");
        overdue.forEach(r -> System.out.println("  " + r.getSummary()));
    }

    private void viewMemberHistory() throws ValidationException, BusinessRuleException, DatabaseException {
        Long memberId = promptLong("Member ID");
        List<BorrowRecord> history = libraryService.getMemberBorrowingHistory(memberId);
        if (history.isEmpty()) {
            System.out.println("No borrowing history found for Member #" + memberId + ".");
            return;
        }
        System.out.println("\nBorrowing History for Member #" + memberId + " (" + history.size() + "):");
        history.forEach(r -> System.out.println("  " + r.getSummary()));
    }

    // -------------------------------------------------------------------------
    // Console Input Helpers
    // -------------------------------------------------------------------------

    private String prompt(String label) {
        System.out.print(label + ": ");
        return scanner.nextLine().trim();
    }

    private int promptInt(String label) throws ValidationException {
        String raw = prompt(label);
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException ex) {
            throw new ValidationException(label + " must be a valid integer.");
        }
    }

    private Long promptLong(String label) throws ValidationException {
        String raw = prompt(label);
        try {
            return Long.parseLong(raw);
        } catch (NumberFormatException ex) {
            throw new ValidationException(label + " must be a valid numeric ID.");
        }
    }

    private LocalDate promptOptionalDate(String label) throws ValidationException {
        String raw = prompt(label);
        if (raw.isEmpty()) {
            return LocalDate.now();
        }
        try {
            return LocalDate.parse(raw);
        } catch (DateTimeParseException ex) {
            throw new ValidationException("Invalid date '" + raw + "'. Use YYYY-MM-DD format.");
        }
    }
}
