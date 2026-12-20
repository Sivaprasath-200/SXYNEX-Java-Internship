package com.swynex.library.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Faculty library member with an 8-book limit, 30-day loan period, and ₹2/day overdue fine.
 */
public class FacultyMember extends LibraryMember {

    public static final int MAX_BOOKS_ALLOWED = 8;
    public static final int LOAN_PERIOD_DAYS = 30;
    public static final BigDecimal DAILY_FINE_RATE = new BigDecimal("2.00");

    public FacultyMember(String fullName, String email, String phone) {
        this(null, fullName, email, phone, true, null, null);
    }

    public FacultyMember(
            Long id,
            String fullName,
            String email,
            String phone,
            boolean active,
            LocalDateTime createdAt,
            LocalDateTime updatedAt) {
        super(id, fullName, email, phone, active, createdAt, updatedAt);
    }

    @Override
    public MemberType getMemberType() {
        return MemberType.FACULTY;
    }

    @Override
    public int getMaxBooksAllowed() {
        return MAX_BOOKS_ALLOWED;
    }

    @Override
    public int getLoanPeriodDays() {
        return LOAN_PERIOD_DAYS;
    }

    @Override
    public BigDecimal getDailyFineRate() {
        return DAILY_FINE_RATE;
    }
}
