package com.swynex.banking.model;

import com.swynex.banking.exception.InsufficientBalanceException;
import com.swynex.banking.exception.InvalidAmountException;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Abstract base class representing a bank account.
 * Demonstrates abstraction, encapsulation, and polymorphic withdrawal rules.
 */
public abstract class BankAccount implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String accountNumber;
    private final String customerId;
    private double balance;
    private String passwordHash;
    private AccountStatus status;
    private int failedLoginAttempts;
    private final LocalDateTime createdAt;
    private final List<Transaction> transactions;

    protected BankAccount(String accountNumber, String customerId, double initialBalance, String passwordHash) {
        this.accountNumber = accountNumber;
        this.customerId = customerId;
        this.balance = roundCurrency(initialBalance);
        this.passwordHash = passwordHash;
        this.status = AccountStatus.ACTIVE;
        this.failedLoginAttempts = 0;
        this.createdAt = LocalDateTime.now();
        this.transactions = new ArrayList<>();
    }

    public abstract AccountType getAccountType();

    public abstract double getMinimumBalance();

    public abstract double getOverdraftLimit();

    public abstract String getAccountRulesSummary();

    /**
     * Withdraws funds according to account-specific rules (polymorphic behavior).
     */
    public abstract void withdraw(double amount) throws InvalidAmountException, InsufficientBalanceException;

    /**
     * Deposits a positive monetary amount into the account.
     */
    public void deposit(double amount) throws InvalidAmountException {
        double validAmount = validatePositiveAmount(amount);
        this.balance = roundCurrency(this.balance + validAmount);
    }

    /**
     * Returns the maximum amount that can currently be withdrawn based on account rules.
     */
    public double getAvailableWithdrawalBalance() {
        double floor = getMinimumBalance() - getOverdraftLimit();
        double available = balance - floor;
        return Math.max(0.0, roundCurrency(available));
    }

    /**
     * Checks whether the account balance is zero so it can be safely closed.
     */
    public boolean hasZeroBalance() {
        return Math.abs(balance) < 0.005;
    }

    /**
     * Restores the account balance during an atomic transaction rollback.
     */
    public void restoreBalance(double previousBalance) {
        this.balance = roundCurrency(previousBalance);
    }

    protected double validatePositiveAmount(double amount) throws InvalidAmountException {
        if (!Double.isFinite(amount) || amount <= 0.0) {
            throw new InvalidAmountException("Amount must be greater than zero.");
        }
        return roundCurrency(amount);
    }

    protected void deductBalance(double amount) {
        this.balance = roundCurrency(this.balance - amount);
    }

    protected static double roundCurrency(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    public void addTransaction(Transaction transaction) {
        if (transaction != null) {
            this.transactions.add(transaction);
        }
    }

    public List<Transaction> getTransactions() {
        return Collections.unmodifiableList(transactions);
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public String getCustomerId() {
        return customerId;
    }

    public double getBalance() {
        return balance;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public AccountStatus getStatus() {
        return status;
    }

    public void setStatus(AccountStatus status) {
        this.status = status;
    }

    public int getFailedLoginAttempts() {
        return failedLoginAttempts;
    }

    public void incrementFailedLoginAttempts() {
        this.failedLoginAttempts++;
    }

    public void resetFailedLoginAttempts() {
        this.failedLoginAttempts = 0;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
