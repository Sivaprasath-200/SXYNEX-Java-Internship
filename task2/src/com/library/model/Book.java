package com.library.model;

/**
 * Inheritance & Polymorphism:
 * Represents a physical or hardcover book in the library.
 * Extends {@link LibraryItem} and provides book-specific late-fee rules.
 */
public class Book extends LibraryItem {

    private static final double DAILY_LATE_FEE = 0.50;

    private String author;
    private String isbn;
    private int pageCount;

    public Book(int id, String title, int publicationYear, String author, String isbn, int pageCount) {
        super(id, title, publicationYear);
        setAuthor(author);
        setIsbn(isbn);
        setPageCount(pageCount);
    }

    public String getAuthor() {
        return author;
    }

    public void setAuthor(String author) {
        if (author == null || author.isBlank()) {
            throw new IllegalArgumentException("Author cannot be null or blank.");
        }
        this.author = author.trim();
    }

    public String getIsbn() {
        return isbn;
    }

    public void setIsbn(String isbn) {
        if (isbn == null || isbn.isBlank()) {
            throw new IllegalArgumentException("ISBN cannot be null or blank.");
        }
        this.isbn = isbn.trim();
    }

    public int getPageCount() {
        return pageCount;
    }

    public void setPageCount(int pageCount) {
        if (pageCount <= 0) {
            throw new IllegalArgumentException("Page count must be positive.");
        }
        this.pageCount = pageCount;
    }

    @Override
    public double calculateLateFee(int daysLate) {
        if (daysLate <= 0) {
            return 0.0;
        }
        return Math.round(daysLate * DAILY_LATE_FEE * 100.0) / 100.0;
    }

    @Override
    public String getItemType() {
        return "Book";
    }

    @Override
    protected String getSpecificDetails() {
        return String.format("Author: %s, ISBN: %s, %d pp.", author, isbn, pageCount);
    }
}
