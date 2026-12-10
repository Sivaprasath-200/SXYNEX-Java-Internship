package com.library.model;

/**
 * Abstraction & Encapsulation & Inheritance:
 * Abstract base class representing any cataloged item in the library.
 * Subclasses inherit shared state and must implement item-specific behavior
 * such as {@link #calculateLateFee(int)} and {@link #getItemType()}.
 */
public abstract class LibraryItem implements Borrowable {

    // Encapsulation: private fields hidden from direct external access
    private final int id;
    private String title;
    private int publicationYear;
    private boolean available;
    private Member borrowedBy;

    protected LibraryItem(int id, String title, int publicationYear) {
        if (id <= 0) {
            throw new IllegalArgumentException("Item ID must be positive.");
        }
        this.id = id;
        setTitle(title);
        setPublicationYear(publicationYear);
        this.available = true;
        this.borrowedBy = null;
    }

    public int getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Title cannot be null or blank.");
        }
        this.title = title.trim();
    }

    public int getPublicationYear() {
        return publicationYear;
    }

    public void setPublicationYear(int publicationYear) {
        if (publicationYear < 1450 || publicationYear > 2100) {
            throw new IllegalArgumentException("Publication year must be between 1450 and 2100.");
        }
        this.publicationYear = publicationYear;
    }

    @Override
    public boolean isAvailable() {
        return available;
    }

    public Member getBorrowedBy() {
        return borrowedBy;
    }

    @Override
    public void checkout(Member member) {
        if (member == null) {
            throw new IllegalArgumentException("Member cannot be null.");
        }
        if (!available) {
            throw new IllegalStateException("Item '" + title + "' (ID: " + id + ") is already checked out.");
        }
        member.recordBorrow(this);
        this.available = false;
        this.borrowedBy = member;
    }

    @Override
    public void returnItem() {
        if (available || borrowedBy == null) {
            throw new IllegalStateException("Item '" + title + "' (ID: " + id + ") is not checked out.");
        }
        borrowedBy.recordReturn(this);
        this.available = true;
        this.borrowedBy = null;
    }

    // Abstraction: Subclasses must define how late fees are calculated
    public abstract double calculateLateFee(int daysLate);

    /**
     * Polymorphism (Method Overloading): Calculates late fee with an optional
     * member discount applied for premium-tier members.
     *
     * @param daysLate number of overdue days
     * @param member   the borrowing member (premium members receive 50% off late fees)
     * @return calculated late fee in dollars
     */
    public double calculateLateFee(int daysLate, Member member) {
        double baseFee = calculateLateFee(daysLate);
        if (member != null && member.getMembershipTier() == Member.Tier.PREMIUM) {
            return Math.round(baseFee * 0.5 * 100.0) / 100.0;
        }
        return baseFee;
    }

    // Abstraction: Subclasses identify their concrete category
    public abstract String getItemType();

    // Abstraction: Subclasses supply type-specific metadata for display
    protected abstract String getSpecificDetails();

    public String getSummary() {
        String status = available ? "Available" : "Borrowed by " + borrowedBy.getName();
        return String.format("[%s #%d] \"%s\" (%d) | %s | Status: %s",
                getItemType(), id, title, publicationYear, getSpecificDetails(), status);
    }

    @Override
    public String toString() {
        return getSummary();
    }
}
