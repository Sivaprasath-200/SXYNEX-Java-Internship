package com.swynex.library.model;

import java.time.LocalDateTime;

/**
 * In-library reference volume restricted to reading room use (non-borrowable).
 */
public class ReferenceBook extends BookItem {

    public ReferenceBook(
            String isbn,
            String title,
            String author,
            String category,
            int totalCopies,
            int availableCopies,
            String shelfLocation) {
        this(null, isbn, title, author, category, totalCopies, availableCopies, shelfLocation, null, null);
    }

    public ReferenceBook(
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
        return BookItemType.REFERENCE;
    }

    @Override
    public boolean isBorrowable() {
        return false;
    }
}
