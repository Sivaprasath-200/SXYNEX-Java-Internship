package com.swynex.library.model;

import com.swynex.library.exception.BusinessRuleException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Represents a borrowing transaction linking a {@link LibraryMember} and a {@link BookItem}.
 * Enforces defensive {@link LoanStatus} transitions and non-negative fine invariants.
 */
public class BorrowRecord implements Identifiable, Auditable {

    private Long id;
    private final Long memberId;
    private final Long bookId;
    private final LocalDate issueDate;
    private final LocalDate dueDate;
    private LocalDate returnDate;
    private BigDecimal fineAmount;
    private LoanStatus status;
    private final LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // Optional joined metadata for reporting views
    private String memberName;
    private MemberType memberType;
    private String bookTitle;
    private String bookIsbn;

    public BorrowRecord(Long memberId, Long bookId, LocalDate issueDate, LocalDate dueDate) {
        this(null, memberId, bookId, issueDate, dueDate, null, BigDecimal.ZERO, LoanStatus.ACTIVE, null, null);
    }

    public BorrowRecord(
            Long id,
            Long memberId,
            Long bookId,
            LocalDate issueDate,
            LocalDate dueDate,
            LocalDate returnDate,
            BigDecimal fineAmount,
            LoanStatus status,
            LocalDateTime createdAt,
            LocalDateTime updatedAt) {
        if (memberId == null || memberId <= 0) {
            throw new IllegalArgumentException("Member ID must be positive.");
        }
        if (bookId == null || bookId <= 0) {
            throw new IllegalArgumentException("Book ID must be positive.");
        }
        Objects.requireNonNull(issueDate, "Issue date must not be null.");
        Objects.requireNonNull(dueDate, "Due date must not be null.");
        if (dueDate.isBefore(issueDate)) {
            throw new IllegalArgumentException("Due date cannot be earlier than issue date.");
        }
        Objects.requireNonNull(status, "Loan status must not be null.");

        BigDecimal normalizedFine = (fineAmount != null ? fineAmount : BigDecimal.ZERO)
                .setScale(2, RoundingMode.HALF_UP);
        if (normalizedFine.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Fine amount cannot be negative.");
        }

        this.id = id;
        this.memberId = memberId;
        this.bookId = bookId;
        this.issueDate = issueDate;
        this.dueDate = dueDate;
        this.returnDate = returnDate;
        this.fineAmount = normalizedFine;
        this.status = status;
        this.createdAt = createdAt != null ? createdAt : LocalDateTime.now();
        this.updatedAt = updatedAt != null ? updatedAt : this.createdAt;
    }

    public void markOverdue() throws BusinessRuleException {
        transitionTo(LoanStatus.OVERDUE);
    }

    public void markReturned(LocalDate actualReturnDate, BigDecimal calculatedFine) throws BusinessRuleException {
        Objects.requireNonNull(actualReturnDate, "Return date must not be null.");
        if (actualReturnDate.isBefore(issueDate)) {
            throw new BusinessRuleException("Return date cannot precede the issue date (" + issueDate + ").");
        }
        BigDecimal safeFine = (calculatedFine != null ? calculatedFine : BigDecimal.ZERO)
                .setScale(2, RoundingMode.HALF_UP);
        if (safeFine.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessRuleException("Calculated fine cannot be negative.");
        }
        transitionTo(LoanStatus.RETURNED);
        this.returnDate = actualReturnDate;
        this.fineAmount = safeFine;
        this.updatedAt = LocalDateTime.now();
    }

    private void transitionTo(LoanStatus nextStatus) throws BusinessRuleException {
        if (!status.canTransitionTo(nextStatus)) {
            throw new BusinessRuleException(
                    "Invalid loan status transition from " + status + " to " + nextStatus + ".");
        }
        this.status = nextStatus;
        this.updatedAt = LocalDateTime.now();
    }

    public void attachDisplayMetadata(String memberName, MemberType memberType, String bookTitle, String bookIsbn) {
        this.memberName = memberName;
        this.memberType = memberType;
        this.bookTitle = bookTitle;
        this.bookIsbn = bookIsbn;
    }

    @Override
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        if (id != null && id <= 0) {
            throw new IllegalArgumentException("Record ID must be positive.");
        }
        this.id = id;
    }

    public Long getMemberId() {
        return memberId;
    }

    public Long getBookId() {
        return bookId;
    }

    public LocalDate getIssueDate() {
        return issueDate;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public LocalDate getReturnDate() {
        return returnDate;
    }

    public BigDecimal getFineAmount() {
        return fineAmount;
    }

    public LoanStatus getStatus() {
        return status;
    }

    public String getMemberName() {
        return memberName;
    }

    public MemberType getMemberType() {
        return memberType;
    }

    public String getBookTitle() {
        return bookTitle;
    }

    public String getBookIsbn() {
        return bookIsbn;
    }

    @Override
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    @Override
    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    @Override
    public String getSummary() {
        String memberLabel = memberName != null ? memberName + " (#" + memberId + ")" : "Member #" + memberId;
        String bookLabel = bookTitle != null ? bookTitle + " (#" + bookId + ")" : "Book #" + bookId;
        return String.format(
                "Loan #%s | %s -> %s | Issued: %s | Due: %s | Returned: %s | Fine: ₹%s | Status: %s",
                id == null ? "NEW" : id,
                memberLabel,
                bookLabel,
                issueDate,
                dueDate,
                returnDate == null ? "-" : returnDate,
                fineAmount.toPlainString(),
                status);
    }
}
