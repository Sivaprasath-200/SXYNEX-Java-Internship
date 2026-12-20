package com.library.model;

/**
 * Inheritance & Polymorphism:
 * Represents an audiobook in the library collection.
 * Audiobooks incur a flat handling fee plus a daily overdue charge.
 */
public class Audiobook extends LibraryItem {

    private static final double HANDLING_FEE = 1.00;
    private static final double DAILY_LATE_FEE = 1.25;

    private String narrator;
    private int durationMinutes;

    public Audiobook(int id, String title, int publicationYear, String narrator, int durationMinutes) {
        super(id, title, publicationYear);
        setNarrator(narrator);
        setDurationMinutes(durationMinutes);
    }

    public String getNarrator() {
        return narrator;
    }

    public void setNarrator(String narrator) {
        if (narrator == null || narrator.isBlank()) {
            throw new IllegalArgumentException("Narrator cannot be null or blank.");
        }
        this.narrator = narrator.trim();
    }

    public int getDurationMinutes() {
        return durationMinutes;
    }

    public void setDurationMinutes(int durationMinutes) {
        if (durationMinutes <= 0) {
            throw new IllegalArgumentException("Duration must be positive.");
        }
        this.durationMinutes = durationMinutes;
    }

    @Override
    public double calculateLateFee(int daysLate) {
        if (daysLate <= 0) {
            return 0.0;
        }
        return Math.round((HANDLING_FEE + daysLate * DAILY_LATE_FEE) * 100.0) / 100.0;
    }

    @Override
    public String getItemType() {
        return "Audiobook";
    }

    @Override
    protected String getSpecificDetails() {
        return String.format("Narrator: %s, Duration: %d mins", narrator, durationMinutes);
    }
}
