package com.swynex.library.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

/**
 * Abstract base entity representing a registered campus library member.
 * Subclasses define role-specific borrowing limits, loan periods, and daily fine rates.
 */
public abstract class LibraryMember implements Identifiable, Auditable {

    private Long id;
    private String fullName;
    private String email;
    private String phone;
    private boolean active;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    protected LibraryMember(
            Long id,
            String fullName,
            String email,
            String phone,
            boolean active,
            LocalDateTime createdAt,
            LocalDateTime updatedAt) {
        this.id = id;
        setFullName(fullName);
        setEmail(email);
        setPhone(phone);
        this.active = active;
        this.createdAt = createdAt != null ? createdAt : LocalDateTime.now();
        this.updatedAt = updatedAt != null ? updatedAt : this.createdAt;
    }

    public abstract MemberType getMemberType();

    public abstract int getMaxBooksAllowed();

    public abstract int getLoanPeriodDays();

    public abstract BigDecimal getDailyFineRate();

    /**
     * Computes overdue fine polymorphically using the subclass's daily fine rate.
     */
    public BigDecimal calculateOverdueFine(LocalDate dueDate, LocalDate returnDate) {
        Objects.requireNonNull(dueDate, "Due date must not be null");
        Objects.requireNonNull(returnDate, "Return date must not be null");
        long overdueDays = ChronoUnit.DAYS.between(dueDate, returnDate);
        if (overdueDays <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return getDailyFineRate()
                .multiply(BigDecimal.valueOf(overdueDays))
                .setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        if (id != null && id <= 0) {
            throw new IllegalArgumentException("Member ID must be positive.");
        }
        this.id = id;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        if (fullName == null || fullName.isBlank()) {
            throw new IllegalArgumentException("Full name cannot be blank.");
        }
        this.fullName = fullName.trim();
        touch();
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Email cannot be blank.");
        }
        this.email = email.trim().toLowerCase();
        touch();
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        if (phone == null || phone.isBlank()) {
            throw new IllegalArgumentException("Phone cannot be blank.");
        }
        this.phone = phone.trim();
        touch();
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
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
                "[#%s] %s (%s) | Email: %s | Limit: %d books / %d days | Fine: ₹%s/day | Status: %s",
                id == null ? "NEW" : id,
                fullName,
                getMemberType(),
                email,
                getMaxBooksAllowed(),
                getLoanPeriodDays(),
                getDailyFineRate().toPlainString(),
                active ? "ACTIVE" : "INACTIVE");
    }
}
