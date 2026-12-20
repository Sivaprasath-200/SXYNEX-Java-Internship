package com.swynex.banking.model;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Immutable record of a single banking transaction.
 */
public class Transaction implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String transactionId;
    private final String accountNumber;
    private final TransactionType type;
    private final double amount;
    private final LocalDateTime timestamp;
    private final String description;
    private final String accountReference;
    private final TransactionStatus status;
    private final double balanceAfter;

    public Transaction(String transactionId,
                       String accountNumber,
                       TransactionType type,
                       double amount,
                       LocalDateTime timestamp,
                       String description,
                       String accountReference,
                       TransactionStatus status,
                       double balanceAfter) {
        this.transactionId = transactionId;
        this.accountNumber = accountNumber;
        this.type = type;
        this.amount = amount;
        this.timestamp = timestamp;
        this.description = description;
        this.accountReference = accountReference;
        this.status = status;
        this.balanceAfter = balanceAfter;
    }

    public String getTransactionId() {
        return transactionId;
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public TransactionType getType() {
        return type;
    }

    public double getAmount() {
        return amount;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public String getDescription() {
        return description;
    }

    public String getAccountReference() {
        return accountReference;
    }

    public TransactionStatus getStatus() {
        return status;
    }

    public double getBalanceAfter() {
        return balanceAfter;
    }
}
