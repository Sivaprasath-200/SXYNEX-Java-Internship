package com.library.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Inheritance & Encapsulation & Polymorphism:
 * Represents a library patron who can borrow items up to their tier limit.
 */
public class Member extends Person {

    public enum Tier {
        STANDARD(3),
        PREMIUM(7);

        private final int maxBorrowLimit;

        Tier(int maxBorrowLimit) {
            this.maxBorrowLimit = maxBorrowLimit;
        }

        public int getMaxBorrowLimit() {
            return maxBorrowLimit;
        }
    }

    private Tier membershipTier;
    private final List<LibraryItem> borrowedItems;

    public Member(int id, String name, String email, Tier membershipTier) {
        super(id, name, email);
        setMembershipTier(membershipTier);
        this.borrowedItems = new ArrayList<>();
    }

    public Tier getMembershipTier() {
        return membershipTier;
    }

    public void setMembershipTier(Tier membershipTier) {
        if (membershipTier == null) {
            throw new IllegalArgumentException("Membership tier cannot be null.");
        }
        this.membershipTier = membershipTier;
    }

    /**
     * Encapsulation: Returns an unmodifiable view so callers cannot mutate
     * the member's internal borrowed list directly.
     */
    public List<LibraryItem> getBorrowedItems() {
        return Collections.unmodifiableList(borrowedItems);
    }

    public int getBorrowLimit() {
        return membershipTier.getMaxBorrowLimit();
    }

    // Package-private hooks used by LibraryItem during checkout/return
    void recordBorrow(LibraryItem item) {
        if (borrowedItems.size() >= getBorrowLimit()) {
            throw new IllegalStateException(
                    getName() + " has reached the borrow limit (" + getBorrowLimit() + ") for " + membershipTier + " tier.");
        }
        borrowedItems.add(item);
    }

    void recordReturn(LibraryItem item) {
        borrowedItems.remove(item);
    }

    @Override
    public String getRoleDescription() {
        return String.format("Library Member (%s Tier, %d/%d items borrowed)",
                membershipTier, borrowedItems.size(), getBorrowLimit());
    }
}
