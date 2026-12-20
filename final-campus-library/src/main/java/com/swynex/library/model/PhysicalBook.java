package com.swynex.library.model;

import java.time.LocalDateTime;

/**
 * Standard circulating book item that members can borrow and take off-campus.
 */
public class PhysicalBook extends BookItem {

    public PhysicalBook(
            String isbn,
            String title,
            String author,
            String category,
            int totalCopies,
            int availableCopies,
            String shelfLocation) {
        this(null, isbn, title, author, category, totalCopies, availableCopies, shelfLocation, null, null);
    }

    public PhysicalBook(
            Long id,
            String isbn,
            String title,
            String author,
            String category,
            int totalCopies,
            int availableCopies,
            String shelfLocation,
            LocalDateTime createdAt,
            LocalDateTime updatedAt) {
        super(id, isbn, title, author, category, totalCopies, availableCopies, shelfLocation, createdAt, updatedAt);
    }

    @Override
    public BookItemType getItemType() {
        return BookItemType.PHYSICAL;
    }

    @Override
    public boolean isBorrowable() {
        return true;
    }
}
