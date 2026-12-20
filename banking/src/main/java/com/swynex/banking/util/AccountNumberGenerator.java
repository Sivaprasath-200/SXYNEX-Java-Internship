package com.swynex.banking.util;

import java.util.concurrent.atomic.AtomicLong;

/**
 * Generates unique sequential identifiers for accounts, customers, and transactions.
 */
public class AccountNumberGenerator {
    public static final long INITIAL_ACCOUNT_NUMBER = 10000001L;
    public static final long INITIAL_CUSTOMER_NUMBER = 1001L;
    public static final long INITIAL_TRANSACTION_NUMBER = 10001L;

    private final AtomicLong nextAccountNumber;
    private final AtomicLong nextCustomerNumber;
    private final AtomicLong nextTransactionNumber;

    public AccountNumberGenerator() {
        this(INITIAL_ACCOUNT_NUMBER, INITIAL_CUSTOMER_NUMBER, INITIAL_TRANSACTION_NUMBER);
    }

    public AccountNumberGenerator(long nextAccountNumber, long nextCustomerNumber, long nextTransactionNumber) {
        this.nextAccountNumber = new AtomicLong(Math.max(INITIAL_ACCOUNT_NUMBER, nextAccountNumber));
        this.nextCustomerNumber = new AtomicLong(Math.max(INITIAL_CUSTOMER_NUMBER, nextCustomerNumber));
        this.nextTransactionNumber = new AtomicLong(Math.max(INITIAL_TRANSACTION_NUMBER, nextTransactionNumber));
    }

    public String nextAccountNumber() {
        return String.valueOf(nextAccountNumber.getAndIncrement());
    }

    public String nextCustomerId() {
        return "CUST" + nextCustomerNumber.getAndIncrement();
    }

    public String nextTransactionId() {
        return "TXN" + nextTransactionNumber.getAndIncrement();
    }

    public long peekNextAccountNumber() {
        return nextAccountNumber.get();
    }

    public long peekNextCustomerNumber() {
        return nextCustomerNumber.get();
    }

    public long peekNextTransactionNumber() {
        return nextTransactionNumber.get();
    }
}
