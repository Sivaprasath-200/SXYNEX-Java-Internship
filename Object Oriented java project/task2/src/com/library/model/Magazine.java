package com.library.model;

/**
 * Inheritance & Polymorphism:
 * Represents a periodical magazine issue in the library.
 * Magazines have a higher daily late fee and a capped maximum penalty.
 */
public class Magazine extends LibraryItem {

    private static final double DAILY_LATE_FEE = 0.75;
    private static final double MAX_LATE_FEE = 15.00;

    private int issueNumber;
    private String publisher;

    public Magazine(int id, String title, int publicationYear, int issueNumber, String publisher) {
        super(id, title, publicationYear);
        setIssueNumber(issueNumber);
        setPublisher(publisher);
    }

    public int getIssueNumber() {
        return issueNumber;
    }

    public void setIssueNumber(int issueNumber) {
        if (issueNumber <= 0) {
            throw new IllegalArgumentException("Issue number must be positive.");
        }
        this.issueNumber = issueNumber;
    }

    public String getPublisher() {
        return publisher;
    }

    public void setPublisher(String publisher) {
        if (publisher == null || publisher.isBlank()) {
            throw new IllegalArgumentException("Publisher cannot be null or blank.");
        }
        this.publisher = publisher.trim();
    }

    @Override
    public double calculateLateFee(int daysLate) {
        if (daysLate <= 0) {
            return 0.0;
        }
        double fee = daysLate * DAILY_LATE_FEE;
        return Math.round(Math.min(fee, MAX_LATE_FEE) * 100.0) / 100.0;
    }

    @Override
    public String getItemType() {
        return "Magazine";
    }

    @Override
    protected String getSpecificDetails() {
        return String.format("Issue #%d, Publisher: %s", issueNumber, publisher);
    }
}
