package com.library.service;

import com.library.model.LibraryItem;
import com.library.model.Member;
import com.library.model.Person;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * Service managing the library's catalog of {@link LibraryItem}s and registered {@link Person}s.
 * Demonstrates Polymorphism (heterogeneous collections and overloaded search methods)
 * and Encapsulation (defensive unmodifiable views and validated operations).
 */
public class LibraryCatalog {

    private final List<LibraryItem> items = new ArrayList<>();
    private final List<Person> people = new ArrayList<>();

    public void addItem(LibraryItem item) {
        if (item == null) {
            throw new IllegalArgumentException("Catalog item cannot be null.");
        }
        if (search(item.getId()).isPresent()) {
            throw new IllegalArgumentException("Duplicate item ID: " + item.getId());
        }
        items.add(item);
    }

    public void registerPerson(Person person) {
        if (person == null) {
            throw new IllegalArgumentException("Person cannot be null.");
        }
        if (findPersonById(person.getId()).isPresent()) {
            throw new IllegalArgumentException("Duplicate person ID: " + person.getId());
        }
        people.add(person);
    }

    public List<LibraryItem> getAllItems() {
        return Collections.unmodifiableList(items);
    }

    public List<Person> getAllPeople() {
        return Collections.unmodifiableList(people);
    }

    public Optional<Person> findPersonById(int id) {
        return people.stream()
                .filter(p -> p.getId() == id)
                .findFirst();
    }

    // --- Polymorphism: Method Overloading for search() ---

    /**
     * Overload 1: Search for a single item by its unique ID.
     */
    public Optional<LibraryItem> search(int id) {
        return items.stream()
                .filter(item -> item.getId() == id)
                .findFirst();
    }

    /**
     * Overload 2: Search for items whose title contains the given keyword (case-insensitive).
     */
    public List<LibraryItem> search(String titleKeyword) {
        if (titleKeyword == null || titleKeyword.isBlank()) {
            return List.of();
        }
        String normalized = titleKeyword.trim().toLowerCase();
        List<LibraryItem> matches = new ArrayList<>();
        for (LibraryItem item : items) {
            if (item.getTitle().toLowerCase().contains(normalized)) {
                matches.add(item);
            }
        }
        return Collections.unmodifiableList(matches);
    }

    /**
     * Overload 3: Search for items matching a title keyword AND a specific {@link LibraryItem} subtype.
     */
    public <T extends LibraryItem> List<T> search(String titleKeyword, Class<T> itemType) {
        if (itemType == null) {
            throw new IllegalArgumentException("Item type cannot be null.");
        }
        List<T> matches = new ArrayList<>();
        for (LibraryItem item : search(titleKeyword)) {
            if (itemType.isInstance(item)) {
                matches.add(itemType.cast(item));
            }
        }
        return Collections.unmodifiableList(matches);
    }

    public void checkoutItem(int itemId, int memberId) {
        LibraryItem item = search(itemId)
                .orElseThrow(() -> new IllegalArgumentException("Item not found with ID: " + itemId));
        Person person = findPersonById(memberId)
                .orElseThrow(() -> new IllegalArgumentException("Person not found with ID: " + memberId));
        if (!(person instanceof Member member)) {
            throw new IllegalArgumentException("Only library members can borrow items (ID " + memberId + " is not a Member).");
        }
        item.checkout(member);
    }

    public double returnItem(int itemId, int daysLate) {
        LibraryItem item = search(itemId)
                .orElseThrow(() -> new IllegalArgumentException("Item not found with ID: " + itemId));
        Member borrower = item.getBorrowedBy();
        double lateFee = item.calculateLateFee(daysLate, borrower);
        item.returnItem();
        return lateFee;
    }
}
