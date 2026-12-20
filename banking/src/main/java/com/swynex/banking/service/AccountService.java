package com.swynex.banking.service;

import com.swynex.banking.exception.AccountBlockedException;
import com.swynex.banking.exception.AccountNotFoundException;
import com.swynex.banking.exception.DuplicateAccountException;
import com.swynex.banking.exception.InsufficientBalanceException;
import com.swynex.banking.exception.InvalidAmountException;
import com.swynex.banking.exception.ValidationException;
import com.swynex.banking.model.AccountStatus;
import com.swynex.banking.model.AccountType;
import com.swynex.banking.model.BankAccount;
import com.swynex.banking.model.CurrentAccount;
import com.swynex.banking.model.Customer;
import com.swynex.banking.model.SavingsAccount;
import com.swynex.banking.model.Transaction;
import com.swynex.banking.model.TransactionStatus;
import com.swynex.banking.model.TransactionType;
import com.swynex.banking.util.InputValidator;
import com.swynex.banking.util.PasswordHasher;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Provides customer and administrative banking operations including account registration,
 * deposits, withdrawals, atomic fund transfers, profile updates, and account lifecycle management.
 */
public class AccountService {
    private final BankingService bankingService;

    public AccountService(BankingService bankingService) {
        this.bankingService = bankingService;
    }

    /**
     * Registers a new customer and opens either a Savings or Current account.
     */
    public BankAccount registerAccount(String fullName,
                                       int age,
                                       String email,
                                       String mobileNumber,
                                       String address,
                                       AccountType accountType,
                                       double initialDeposit,
                                       String password)
            throws ValidationException, DuplicateAccountException, InvalidAmountException {

        String validName = InputValidator.validateName(fullName);
        int validAge = InputValidator.validateAge(age);
        String validEmail = InputValidator.validateEmail(email);
        String validMobile = InputValidator.validateMobileNumber(mobileNumber);
        String validAddress = InputValidator.validateAddress(address);
        String validPassword = InputValidator.validatePassword(password);
        double validDeposit = InputValidator.validatePositiveAmount(initialDeposit);

        if (accountType == null) {
            throw new ValidationException("Account type must be selected (SAVINGS or CURRENT).");
        }

        if (bankingService.isEmailRegistered(validEmail)) {
            throw new DuplicateAccountException("An account with email '" + validEmail + "' is already registered.");
        }

        if (accountType == AccountType.SAVINGS && validDeposit < SavingsAccount.MINIMUM_BALANCE) {
            throw new InvalidAmountException(
                    String.format("Savings Account requires a minimum initial deposit of Rs. %,.2f.",
                            SavingsAccount.MINIMUM_BALANCE));
        }

        String customerId = bankingService.getIdGenerator().nextCustomerId();
        String accountNumber = bankingService.getIdGenerator().nextAccountNumber();
        String passwordHash = PasswordHasher.hashPassword(validPassword);

        Customer customer = new Customer(customerId, validName, validAge, validEmail, validMobile, validAddress);
        BankAccount account = createAccountInstance(accountType, accountNumber, customerId, validDeposit, passwordHash);

        Transaction openingTxn = new Transaction(
                bankingService.getIdGenerator().nextTransactionId(),
                accountNumber,
                TransactionType.DEPOSIT,
                validDeposit,
                LocalDateTime.now(),
                "Initial account opening deposit",
                accountNumber,
                TransactionStatus.SUCCESS,
                account.getBalance()
        );

        bankingService.addCustomerAndAccount(customer, account);
        bankingService.recordTransaction(account, openingTxn);

        try {
            bankingService.saveState();
        } catch (RuntimeException ex) {
            bankingService.removeLastGlobalTransaction(openingTxn);
            bankingService.removeCustomerAndAccount(customer, account);
            throw ex;
        }

        return account;
    }

    private BankAccount createAccountInstance(AccountType accountType,
                                              String accountNumber,
                                              String customerId,
                                              double initialDeposit,
                                              String passwordHash) {
        if (accountType == AccountType.SAVINGS) {
            return new SavingsAccount(accountNumber, customerId, initialDeposit, passwordHash);
        }
        return new CurrentAccount(accountNumber, customerId, initialDeposit, passwordHash);
    }

    /**
     * Deposits money into an active account and records the transaction.
     */
    public Transaction deposit(String accountNumber, double amount)
            throws AccountNotFoundException, AccountBlockedException, InvalidAmountException {
        BankAccount account = getActiveAccount(accountNumber);
        double validAmount = InputValidator.validatePositiveAmount(amount);
        double previousBalance = account.getBalance();

        account.deposit(validAmount);
        Transaction txn = new Transaction(
                bankingService.getIdGenerator().nextTransactionId(),
                account.getAccountNumber(),
                TransactionType.DEPOSIT,
                validAmount,
                LocalDateTime.now(),
                "Cash deposit",
                account.getAccountNumber(),
                TransactionStatus.SUCCESS,
                account.getBalance()
        );

        try {
            bankingService.recordTransaction(account, txn);
            bankingService.saveState();
        } catch (RuntimeException ex) {
            account.restoreBalance(previousBalance);
            bankingService.removeLastGlobalTransaction(txn);
            throw ex;
        }

        return txn;
    }

    /**
     * Withdraws money from an active account using polymorphic account rules.
     */
    public Transaction withdraw(String accountNumber, double amount)
            throws AccountNotFoundException, AccountBlockedException, InvalidAmountException, InsufficientBalanceException {
        BankAccount account = getActiveAccount(accountNumber);
        double validAmount = InputValidator.validatePositiveAmount(amount);
        double previousBalance = account.getBalance();

        account.withdraw(validAmount);
        Transaction txn = new Transaction(
                bankingService.getIdGenerator().nextTransactionId(),
                account.getAccountNumber(),
                TransactionType.WITHDRAWAL,
                validAmount,
                LocalDateTime.now(),
                "Cash withdrawal",
                account.getAccountNumber(),
                TransactionStatus.SUCCESS,
                account.getBalance()
        );

        try {
            bankingService.recordTransaction(account, txn);
            bankingService.saveState();
        } catch (RuntimeException ex) {
            account.restoreBalance(previousBalance);
            bankingService.removeLastGlobalTransaction(txn);
            throw ex;
        }

        return txn;
    }

    /**
     * Atomically transfers funds from sender to receiver. If receiver credit or persistence fails,
     * sender's balance is restored cleanly.
     */
    public TransferReceipt transfer(String senderAccountNumber, String receiverAccountNumber, double amount)
            throws AccountNotFoundException, AccountBlockedException, ValidationException,
            InvalidAmountException, InsufficientBalanceException {

        String cleanSender = InputValidator.validateAccountNumber(senderAccountNumber);
        String cleanReceiver = InputValidator.validateAccountNumber(receiverAccountNumber);

        if (cleanSender.equals(cleanReceiver)) {
            throw new ValidationException("Cannot transfer money to the same account.");
        }

        BankAccount sender = getActiveAccount(cleanSender);
        BankAccount receiver = getActiveAccount(cleanReceiver);
        double validAmount = InputValidator.validatePositiveAmount(amount);

        double senderPreviousBalance = sender.getBalance();
        double receiverPreviousBalance = receiver.getBalance();

        sender.withdraw(validAmount);

        Transaction sentTxn = null;
        Transaction receivedTxn = null;
        try {
            receiver.deposit(validAmount);
            LocalDateTime now = LocalDateTime.now();

            Customer senderCustomer = bankingService.getCustomer(sender.getCustomerId());
            Customer receiverCustomer = bankingService.getCustomer(receiver.getCustomerId());

            sentTxn = new Transaction(
                    bankingService.getIdGenerator().nextTransactionId(),
                    sender.getAccountNumber(),
                    TransactionType.TRANSFER_SENT,
                    validAmount,
                    now,
                    "Transfer to " + receiverCustomer.getFullName(),
                    receiver.getAccountNumber(),
                    TransactionStatus.SUCCESS,
                    sender.getBalance()
            );

            receivedTxn = new Transaction(
                    bankingService.getIdGenerator().nextTransactionId(),
                    receiver.getAccountNumber(),
                    TransactionType.TRANSFER_RECEIVED,
                    validAmount,
                    now,
                    "Transfer from " + senderCustomer.getFullName(),
                    sender.getAccountNumber(),
                    TransactionStatus.SUCCESS,
                    receiver.getBalance()
            );

            bankingService.recordTransaction(sender, sentTxn);
            bankingService.recordTransaction(receiver, receivedTxn);
            bankingService.saveState();

            return new TransferReceipt(sentTxn, receivedTxn, receiverCustomer.getFullName());
        } catch (InvalidAmountException | AccountNotFoundException | RuntimeException ex) {
            sender.restoreBalance(senderPreviousBalance);
            receiver.restoreBalance(receiverPreviousBalance);
            if (sentTxn != null) {
                bankingService.removeLastGlobalTransaction(sentTxn);
            }
            if (receivedTxn != null) {
                bankingService.removeLastGlobalTransaction(receivedTxn);
            }
            if (ex instanceof InvalidAmountException) {
                throw (InvalidAmountException) ex;
            }
            if (ex instanceof AccountNotFoundException) {
                throw (AccountNotFoundException) ex;
            }
            throw (RuntimeException) ex;
        }
    }

    public List<Transaction> getTransactionHistory(String accountNumber) throws AccountNotFoundException {
        BankAccount account = bankingService.getAccount(accountNumber);
        List<Transaction> history = new ArrayList<>(account.getTransactions());
        history.sort(Comparator.comparing(Transaction::getTimestamp));
        return history;
    }

    public Customer getCustomerForAccount(BankAccount account) throws AccountNotFoundException {
        return bankingService.getCustomer(account.getCustomerId());
    }

    public void updateCustomerDetails(String accountNumber,
                                      String fullName,
                                      int age,
                                      String email,
                                      String mobileNumber,
                                      String address)
            throws AccountNotFoundException, AccountBlockedException, ValidationException, DuplicateAccountException {
        BankAccount account = getActiveAccount(accountNumber);
        Customer customer = bankingService.getCustomer(account.getCustomerId());

        String validName = InputValidator.validateName(fullName);
        int validAge = InputValidator.validateAge(age);
        String validEmail = InputValidator.validateEmail(email);
        String validMobile = InputValidator.validateMobileNumber(mobileNumber);
        String validAddress = InputValidator.validateAddress(address);

        String existingOwner = bankingService.getCustomerIdByEmail(validEmail);
        if (existingOwner != null && !existingOwner.equals(customer.getCustomerId())) {
            throw new DuplicateAccountException("Email '" + validEmail + "' is already used by another customer.");
        }

        String oldEmail = customer.getEmail();
        customer.setFullName(validName);
        customer.setAge(validAge);
        customer.setEmail(validEmail);
        customer.setMobileNumber(validMobile);
        customer.setAddress(validAddress);
        bankingService.updateEmailMapping(oldEmail, validEmail, customer.getCustomerId());
        bankingService.saveState();
    }

    public void closeAccount(String accountNumber)
            throws AccountNotFoundException, AccountBlockedException, ValidationException {
        BankAccount account = bankingService.getAccount(accountNumber);
        if (account.getStatus() == AccountStatus.CLOSED) {
            throw new ValidationException("This account is already closed.");
        }
        if (account.getStatus() == AccountStatus.BLOCKED) {
            throw new AccountBlockedException("Blocked accounts cannot be closed. Contact an administrator first.");
        }
        if (!account.hasZeroBalance()) {
            throw new ValidationException(
                    String.format("Account cannot be closed while a balance remains (Current Balance: Rs. %,.2f). Please withdraw or settle balance to Rs. 0.00 first.",
                            account.getBalance()));
        }

        account.setStatus(AccountStatus.CLOSED);
        bankingService.saveState();
    }

    // ---- Admin Operations ----

    public List<BankAccount> getAllAccounts() {
        List<BankAccount> list = bankingService.getAllAccounts();
        list.sort(Comparator.comparing(BankAccount::getAccountNumber));
        return list;
    }

    public BankAccount findAccountByNumber(String accountNumber) throws AccountNotFoundException {
        return bankingService.getAccount(accountNumber);
    }

    public List<BankAccount> searchAccountsByCustomerName(String nameQuery) throws ValidationException {
        String cleanQuery = InputValidator.normalize(nameQuery).toLowerCase(Locale.ROOT);
        if (cleanQuery.isEmpty()) {
            throw new ValidationException("Search name must not be empty.");
        }

        List<BankAccount> matches = new ArrayList<>();
        for (BankAccount account : bankingService.getAllAccounts()) {
            Customer customer = bankingService.getCustomerMapView().get(account.getCustomerId());
            if (customer != null && customer.getFullName().toLowerCase(Locale.ROOT).contains(cleanQuery)) {
                matches.add(account);
            }
        }
        matches.sort(Comparator.comparing(BankAccount::getAccountNumber));
        return matches;
    }

    public double getTotalBankDeposits() {
        double total = 0.0;
        for (BankAccount account : bankingService.getAllAccounts()) {
            if (account.getStatus() != AccountStatus.CLOSED) {
                total += account.getBalance();
            }
        }
        return InputValidator.roundAmount(total);
    }

    public int getTotalCustomerCount() {
        return bankingService.getTotalCustomerCount();
    }

    public List<Transaction> getAllTransactions() {
        List<Transaction> list = new ArrayList<>(bankingService.getAllTransactions());
        list.sort(Comparator.comparing(Transaction::getTimestamp));
        return list;
    }

    public void blockAccount(String accountNumber) throws AccountNotFoundException, ValidationException {
        BankAccount account = bankingService.getAccount(accountNumber);
        if (account.getStatus() == AccountStatus.CLOSED) {
            throw new ValidationException("Cannot block a closed account.");
        }
        if (account.getStatus() == AccountStatus.BLOCKED) {
            throw new ValidationException("Account " + accountNumber + " is already blocked.");
        }
        account.setStatus(AccountStatus.BLOCKED);
        bankingService.saveState();
    }

    public void unblockAccount(String accountNumber) throws AccountNotFoundException, ValidationException {
        BankAccount account = bankingService.getAccount(accountNumber);
        if (account.getStatus() == AccountStatus.CLOSED) {
            throw new ValidationException("Cannot unblock a closed account.");
        }
        if (account.getStatus() == AccountStatus.ACTIVE) {
            throw new ValidationException("Account " + accountNumber + " is already active.");
        }
        account.setStatus(AccountStatus.ACTIVE);
        account.resetFailedLoginAttempts();
        bankingService.saveState();
    }

    public java.util.Map<String, Customer> getCustomerMap() {
        return bankingService.getCustomerMapView();
    }

    private BankAccount getActiveAccount(String accountNumber)
            throws AccountNotFoundException, AccountBlockedException {
        BankAccount account = bankingService.getAccount(accountNumber);
        if (account.getStatus() == AccountStatus.BLOCKED) {
            throw new AccountBlockedException("Account " + accountNumber + " is blocked. Operation not permitted.");
        }
        if (account.getStatus() == AccountStatus.CLOSED) {
            throw new AccountBlockedException("Account " + accountNumber + " is closed. Operation not permitted.");
        }
        return account;
    }

    /**
     * Transfer confirmation summary returned after an atomic fund transfer.
     */
    public static class TransferReceipt {
        private final Transaction senderTransaction;
        private final Transaction receiverTransaction;
        private final String receiverName;

        public TransferReceipt(Transaction senderTransaction,
                               Transaction receiverTransaction,
                               String receiverName) {
            this.senderTransaction = senderTransaction;
            this.receiverTransaction = receiverTransaction;
            this.receiverName = receiverName;
        }

        public Transaction getSenderTransaction() {
            return senderTransaction;
        }

        public Transaction getReceiverTransaction() {
            return receiverTransaction;
        }

        public String getReceiverName() {
            return receiverName;
        }
    }
}
