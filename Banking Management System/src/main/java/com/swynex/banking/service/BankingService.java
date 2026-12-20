package com.swynex.banking.service;

import com.swynex.banking.exception.AccountNotFoundException;
import com.swynex.banking.model.BankAccount;
import com.swynex.banking.model.Customer;
import com.swynex.banking.model.Transaction;
import com.swynex.banking.util.AccountNumberGenerator;
import com.swynex.banking.util.BankDataSnapshot;
import com.swynex.banking.util.FileStorage;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Core banking data coordinator managing in-memory collections (HashMap and ArrayList)
 * synchronized with persistent local FileStorage.
 */
public class BankingService {
    private final Map<String, Customer> customers;
    private final Map<String, BankAccount> accounts;
    private final Map<String, String> emailToCustomerId;
    private final List<Transaction> allTransactions;
    private final FileStorage fileStorage;
    private final AccountNumberGenerator idGenerator;

    public BankingService() {
        this(new FileStorage());
    }

    public BankingService(FileStorage fileStorage) {
        this.fileStorage = fileStorage;
        BankDataSnapshot snapshot = fileStorage.load();
        this.customers = new HashMap<>(snapshot.getCustomers());
        this.accounts = new HashMap<>(snapshot.getAccounts());
        this.emailToCustomerId = new HashMap<>(snapshot.getEmailToCustomerId());
        this.allTransactions = new ArrayList<>(snapshot.getAllTransactions());
        this.idGenerator = new AccountNumberGenerator(
                snapshot.getNextAccountNumber(),
                snapshot.getNextCustomerNumber(),
                snapshot.getNextTransactionNumber());
    }

    public AccountNumberGenerator getIdGenerator() {
        return idGenerator;
    }

    public boolean isEmailRegistered(String normalizedEmail) {
        return emailToCustomerId.containsKey(normalizedEmail.toLowerCase(Locale.ROOT));
    }

    public String getCustomerIdByEmail(String normalizedEmail) {
        return emailToCustomerId.get(normalizedEmail.toLowerCase(Locale.ROOT));
    }

    public void updateEmailMapping(String oldEmail, String newEmail, String customerId) {
        if (oldEmail != null) {
            emailToCustomerId.remove(oldEmail.toLowerCase(Locale.ROOT));
        }
        if (newEmail != null) {
            emailToCustomerId.put(newEmail.toLowerCase(Locale.ROOT), customerId);
        }
    }

    public void addCustomerAndAccount(Customer customer, BankAccount account) {
        customers.put(customer.getCustomerId(), customer);
        accounts.put(account.getAccountNumber(), account);
        emailToCustomerId.put(customer.getEmail().toLowerCase(Locale.ROOT), customer.getCustomerId());
    }

    public void removeCustomerAndAccount(Customer customer, BankAccount account) {
        if (customer != null) {
            customers.remove(customer.getCustomerId());
            emailToCustomerId.remove(customer.getEmail().toLowerCase(Locale.ROOT));
        }
        if (account != null) {
            accounts.remove(account.getAccountNumber());
        }
    }

    public BankAccount getAccount(String accountNumber) throws AccountNotFoundException {
        BankAccount account = accounts.get(accountNumber);
        if (account == null) {
            throw new AccountNotFoundException("No bank account found with account number: " + accountNumber);
        }
        return account;
    }

    public Customer getCustomer(String customerId) throws AccountNotFoundException {
        Customer customer = customers.get(customerId);
        if (customer == null) {
            throw new AccountNotFoundException("Customer record not found for ID: " + customerId);
        }
        return customer;
    }

    public void recordTransaction(BankAccount account, Transaction transaction) {
        account.addTransaction(transaction);
        allTransactions.add(transaction);
    }

    public void removeLastGlobalTransaction(Transaction transaction) {
        allTransactions.remove(transaction);
    }

    public List<BankAccount> getAllAccounts() {
        return new ArrayList<>(accounts.values());
    }

    public List<Customer> getAllCustomers() {
        return new ArrayList<>(customers.values());
    }

    public Map<String, Customer> getCustomerMapView() {
        return Collections.unmodifiableMap(customers);
    }

    public List<Transaction> getAllTransactions() {
        return Collections.unmodifiableList(allTransactions);
    }

    public int getTotalCustomerCount() {
        return customers.size();
    }

    /**
     * Persists the full bank state atomically to disk.
     */
    public synchronized void saveState() {
        BankDataSnapshot snapshot = new BankDataSnapshot(
                customers,
                accounts,
                emailToCustomerId,
                allTransactions,
                idGenerator.peekNextAccountNumber(),
                idGenerator.peekNextCustomerNumber(),
                idGenerator.peekNextTransactionNumber()
        );
        try {
            fileStorage.save(snapshot);
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to persist banking data: " + ex.getMessage(), ex);
        }
    }
}
