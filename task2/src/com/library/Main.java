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
import java.util.Scanner;

/**
 * Entry point for the Library Management System OOP Project.
 * Run with no arguments (or {@code --demo}) to execute the structured OOP pillars showcase,
 * or pass {@code --interactive} to use the console menu.
 */
public class Main {

    public static void main(String[] args) {
        LibraryCatalog catalog = seedSampleData();

        if (args.length > 0 && "--interactive".equalsIgnoreCase(args[0])) {
            runInteractiveMenu(catalog);
        } else {
            runOopShowcase(catalog);
        }
    }

    private static LibraryCatalog seedSampleData() {
        LibraryCatalog catalog = new LibraryCatalog();

        // Subclasses of LibraryItem (Inheritance)
        catalog.addItem(new Book(101, "Effective Java", 2018, "Joshua Bloch", "978-0134685991", 416));
        catalog.addItem(new Book(102, "Clean Code", 2008, "Robert C. Martin", "978-0132350884", 464));
        catalog.addItem(new Magazine(201, "IEEE Software", 2026, 42, "IEEE Computer Society"));
        catalog.addItem(new Audiobook(301, "Design Patterns Explained", 2022, "Alan Shalloway", 540));

        // Subclasses of Person (Inheritance)
        catalog.registerPerson(new Member(1, "Alice Johnson", "alice@example.com", Member.Tier.STANDARD));
        catalog.registerPerson(new Member(2, "Bob Smith", "bob@example.com", Member.Tier.PREMIUM));
        catalog.registerPerson(new Librarian(3, "Clara Diaz", "clara@library.org", "EMP-007", "Technical Services"));

        return catalog;
    }

    private static void runOopShowcase(LibraryCatalog catalog) {
        System.out.println("============================================================");
        System.out.println("   LIBRARY MANAGEMENT SYSTEM - 4 PILLARS OF OOP SHOWCASE    ");
        System.out.println("============================================================\n");

        // 1. ENCAPSULATION
        System.out.println("1) ENCAPSULATION (private fields + validated getters/setters)");
        Book effectiveJava = (Book) catalog.search(101).orElseThrow();
        System.out.println("   Initial title via getter: " + effectiveJava.getTitle());
        effectiveJava.setTitle("Effective Java (3rd Edition)");
        System.out.println("   Updated title via setter: " + effectiveJava.getTitle());
        try {
            effectiveJava.setPageCount(-10);
        } catch (IllegalArgumentException ex) {
            System.out.println("   Validation blocked invalid state: " + ex.getMessage());
        }
        System.out.println();

        // 2. INHERITANCE
        System.out.println("2) INHERITANCE (LibraryItem -> Book/Magazine/Audiobook; Person -> Member/Librarian)");
        System.out.println("   People in system:");
        for (Person person : catalog.getAllPeople()) {
            System.out.println("   - " + person);
        }
        System.out.println();

        // 3. ABSTRACTION
        System.out.println("3) ABSTRACTION (Borrowable interface & abstract LibraryItem contract)");
        Borrowable borrowableBook = catalog.search(101).orElseThrow();
        Member alice = (Member) catalog.findPersonById(1).orElseThrow();
        borrowableBook.checkout(alice);
        System.out.println("   Checked out via Borrowable interface: " + borrowableBook);
        System.out.println("   Is available now? " + borrowableBook.isAvailable());
        borrowableBook.returnItem();
        System.out.println("   Returned via Borrowable interface. Available now? " + borrowableBook.isAvailable());
        System.out.println();

        // 4. POLYMORPHISM (Overriding + Overloading)
        System.out.println("4) POLYMORPHISM (Runtime Overriding & Compile-time Overloading)");
        int overdueDays = 5;
        Member bob = (Member) catalog.findPersonById(2).orElseThrow();
        System.out.println("   a) Method Overriding - Late fees for " + overdueDays + " days overdue:");
        for (LibraryItem item : catalog.getAllItems()) {
            double standardFee = item.calculateLateFee(overdueDays);
            double premiumFee = item.calculateLateFee(overdueDays, bob); // overloaded with Member discount
            System.out.printf("      - %-10s \"%s\": Standard=$%.2f | Premium Member (Overloaded)=$%.2f%n",
                    item.getItemType(), item.getTitle(), standardFee, premiumFee);
        }

        System.out.println("   b) Method Overloading - LibraryCatalog.search(...) variants:");
        System.out.println("      - search(201) -> " + catalog.search(201).map(LibraryItem::getTitle).orElse("Not found"));
        List<LibraryItem> codeMatches = catalog.search("Code");
        System.out.println("      - search(\"Code\") -> " + codeMatches.size() + " match(es): " + codeMatches);
        List<Book> bookMatches = catalog.search("Java", Book.class);
        System.out.println("      - search(\"Java\", Book.class) -> " + bookMatches.size() + " Book match(es): " + bookMatches);
        System.out.println();

        // Checkout & Return workflow summary
        System.out.println("5) END-TO-END WORKFLOW (Checkout -> Overdue Return)");
        catalog.checkoutItem(301, 2); // Bob (PREMIUM) checks out Audiobook #301
        System.out.println("   After checkout: " + catalog.search(301).orElseThrow());
        double feeCharged = catalog.returnItem(301, 4);
        System.out.printf("   Returned Audiobook #301 (4 days late, Bob PREMIUM tier) -> Fee charged: $%.2f%n", feeCharged);
        System.out.println("   Final status:   " + catalog.search(301).orElseThrow());
    }

    private static void runInteractiveMenu(LibraryCatalog catalog) {
        Scanner scanner = new Scanner(System.in);
        boolean running = true;
        while (running) {
            System.out.println("\n--- Library Management System ---");
            System.out.println("1. List all catalog items");
            System.out.println("2. List all people");
            System.out.println("3. Search catalog by title");
            System.out.println("4. Checkout item");
            System.out.println("5. Return item");
            System.out.println("6. Run OOP Showcase");
            System.out.println("0. Exit");
            System.out.print("Select option: ");

            String choice = scanner.nextLine().trim();
            try {
                switch (choice) {
                    case "1" -> catalog.getAllItems().forEach(System.out::println);
                    case "2" -> catalog.getAllPeople().forEach(System.out::println);
                    case "3" -> {
                        System.out.print("Enter title keyword: ");
                        String keyword = scanner.nextLine();
                        List<LibraryItem> results = catalog.search(keyword);
                        if (results.isEmpty()) {
                            System.out.println("No items matched.");
                        } else {
                            results.forEach(System.out::println);
                        }
                    }
                    case "4" -> {
                        System.out.print("Enter Item ID: ");
                        int itemId = Integer.parseInt(scanner.nextLine().trim());
                        System.out.print("Enter Member ID: ");
                        int memberId = Integer.parseInt(scanner.nextLine().trim());
                        catalog.checkoutItem(itemId, memberId);
                        System.out.println("Checkout successful.");
                    }
                    case "5" -> {
                        System.out.print("Enter Item ID: ");
                        int itemId = Integer.parseInt(scanner.nextLine().trim());
                        System.out.print("Enter days late (0 if on time): ");
                        int daysLate = Integer.parseInt(scanner.nextLine().trim());
                        double fee = catalog.returnItem(itemId, daysLate);
                        System.out.printf("Return successful. Late fee: $%.2f%n", fee);
                    }
                    case "6" -> runOopShowcase(catalog);
                    case "0" -> running = false;
                    default -> System.out.println("Invalid option.");
                }
            } catch (Exception ex) {
                System.out.println("Error: " + ex.getMessage());
            }
        }
    }
}
