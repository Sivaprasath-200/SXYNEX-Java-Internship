package com.swynex.banking.util;

import com.swynex.banking.model.BankAccount;
import com.swynex.banking.model.Customer;
import com.swynex.banking.model.Transaction;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Serializable snapshot of the entire bank state for atomic persistence.
 */
public class BankDataSnapshot implements Serializable {
    private static final long serialVersionUID = 1L;

    private final Map<String, Customer> customers;
    private final Map<String, BankAccount> accounts;
    private final Map<String, String> emailToCustomerId;
    private final List<Transaction> allTransactions;
    private final long nextAccountNumber;
    private final long nextCustomerNumber;
    private final long nextTransactionNumber;

    public BankDataSnapshot() {
        this(new HashMap<>(),
                new HashMap<>(),
                new HashMap<>(),
                new ArrayList<>(),
                AccountNumberGenerator.INITIAL_ACCOUNT_NUMBER,
                AccountNumberGenerator.INITIAL_CUSTOMER_NUMBER,
                AccountNumberGenerator.INITIAL_TRANSACTION_NUMBER);
    }

    public BankDataSnapshot(Map<String, Customer> customers,
                            Map<String, BankAccount> accounts,
                            Map<String, String> emailToCustomerId,
                            List<Transaction> allTransactions,
                            long nextAccountNumber,
                            long nextCustomerNumber,
                            long nextTransactionNumber) {
        this.customers = new HashMap<>(customers);
        this.accounts = new HashMap<>(accounts);
        this.emailToCustomerId = new HashMap<>(emailToCustomerId);
        this.allTransactions = new ArrayList<>(allTransactions);
        this.nextAccountNumber = nextAccountNumber;
        this.nextCustomerNumber = nextCustomerNumber;
        this.nextTransactionNumber = nextTransactionNumber;
    }

    public Map<String, Customer> getCustomers() {
        return customers;
    }

    public Map<String, BankAccount> getAccounts() {
        return accounts;
    }

    public Map<String, String> getEmailToCustomerId() {
        return emailToCustomerId;
    }

    public List<Transaction> getAllTransactions() {
        return allTransactions;
    }

    public long getNextAccountNumber() {
        return nextAccountNumber;
    }

    public long getNextCustomerNumber() {
        return nextCustomerNumber;
    }

    public long getNextTransactionNumber() {
        return nextTransactionNumber;
    }
}
