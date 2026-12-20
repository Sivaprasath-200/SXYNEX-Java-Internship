package com.swynex.library.model;

import com.swynex.library.exception.BusinessRuleException;

import java.time.LocalDateTime;

/**
 * Abstract base entity representing a catalogued book resource in the library.
 */
public abstract class BookItem implements Identifiable, Auditable {

    private Long id;
    private String isbn;
    private String title;
    private String author;
    private String category;
    private int totalCopies;
    private int availableCopies;
    private String shelfLocation;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    protected BookItem(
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
        this.id = id;
        setIsbn(isbn);
        setTitle(title);
        setAuthor(author);
        setCategory(category);
        setCopyCounts(totalCopies, availableCopies);
        setShelfLocation(shelfLocation);
        this.createdAt = createdAt != null ? createdAt : LocalDateTime.now();
        this.updatedAt = updatedAt != null ? updatedAt : this.createdAt;
    }

    public abstract BookItemType getItemType();

    public abstract boolean isBorrowable();

    public void borrowOneCopy() throws BusinessRuleException {
        if (!isBorrowable()) {
            throw new BusinessRuleException(
                    "Book '" + title + "' is a REFERENCE item and is restricted to in-library use.");
        }
        if (availableCopies <= 0) {
            throw new BusinessRuleException(
                    "Book '" + title + "' currently has 0 available copies.");
        }
        this.availableCopies -= 1;
        touch();
    }

    public void returnOneCopy() throws BusinessRuleException {
        if (availableCopies >= totalCopies) {
            throw new BusinessRuleException(
                    "Cannot increment available copies beyond total copies (" + totalCopies + ").");
        }
        this.availableCopies += 1;
        touch();
    }

    public final void setCopyCounts(int totalCopies, int availableCopies) {
        if (totalCopies <= 0) {
            throw new IllegalArgumentException("Total copies must be positive.");
        }
        if (availableCopies < 0 || availableCopies > totalCopies) {
            throw new IllegalArgumentException(
                    "Available copies must be between 0 and total copies (" + totalCopies + ").");
        }
        this.totalCopies = totalCopies;
        this.availableCopies = availableCopies;
        touch();
    }

    @Override
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        if (id != null && id <= 0) {
            throw new IllegalArgumentException("Book ID must be positive.");
        }
        this.id = id;
    }

    public String getIsbn() {
        return isbn;
    }

    public void setIsbn(String isbn) {
        if (isbn == null || isbn.isBlank()) {
            throw new IllegalArgumentException("ISBN cannot be blank.");
        }
        this.isbn = isbn.trim().toUpperCase();
        touch();
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Book title cannot be blank.");
        }
        this.title = title.trim();
        touch();
    }

    public String getAuthor() {
        return author;
    }

    public void setAuthor(String author) {
        if (author == null || author.isBlank()) {
            throw new IllegalArgumentException("Author cannot be blank.");
        }
        this.author = author.trim();
        touch();
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        if (category == null || category.isBlank()) {
            throw new IllegalArgumentException("Category cannot be blank.");
        }
        this.category = category.trim();
        touch();
    }

    public int getTotalCopies() {
        return totalCopies;
    }

    public int getAvailableCopies() {
        return availableCopies;
    }

    public String getShelfLocation() {
        return shelfLocation;
    }

    public void setShelfLocation(String shelfLocation) {
        if (shelfLocation == null || shelfLocation.isBlank()) {
            throw new IllegalArgumentException("Shelf location cannot be blank.");
        }
        this.shelfLocation = shelfLocation.trim();
        touch();
    }

    @Override
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    @Override
    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    protected void touch() {
        this.updatedAt = LocalDateTime.now();
    }

    @Override
    public String getSummary() {
        return String.format(
                "[#%s] %s by %s | ISBN: %s | Type: %s | Copies: %d/%d | Shelf: %s",
                id == null ? "NEW" : id,
                title,
                author,
                isbn,
                getItemType(),
                availableCopies,
                totalCopies,
                shelfLocation);
    }
}
