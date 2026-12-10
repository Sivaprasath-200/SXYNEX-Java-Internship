package com.library.model;

/**
 * Abstraction: Defines the contract for any item in the library that can be
 * borrowed and returned by a library member.
 */
public interface Borrowable {

    /**
     * Checks out this item to the given member.
     *
     * @param member the member borrowing the item
     * @throws IllegalStateException if the item is already checked out or the member is at capacity
     */
    void checkout(Member member);

    /**
     * Returns this item to the library, making it available again.
     *
     * @throws IllegalStateException if the item is not currently checked out
     */
    void returnItem();

    /**
     * @return true if the item is currently available for borrowing
     */
    boolean isAvailable();
}
