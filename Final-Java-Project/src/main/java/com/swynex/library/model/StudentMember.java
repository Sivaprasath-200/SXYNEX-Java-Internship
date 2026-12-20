package com.swynex.library.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Student library member with a 3-book limit, 14-day loan period, and ₹5/day overdue fine.
 */
public class StudentMember extends LibraryMember {

    public static final int MAX_BOOKS_ALLOWED = 3;
    public static final int LOAN_PERIOD_DAYS = 14;
    public static final BigDecimal DAILY_FINE_RATE = new BigDecimal("5.00");

    public StudentMember(String fullName, String email, String phone) {
        this(null, fullName, email, phone, true, null, null);
    }

    public StudentMember(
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
        return MemberType.STUDENT;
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
