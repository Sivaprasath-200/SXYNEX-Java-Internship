package com.swynex.banking.menu;

import com.swynex.banking.exception.AccountBlockedException;
import com.swynex.banking.exception.AccountNotFoundException;
import com.swynex.banking.exception.AuthenticationException;
import com.swynex.banking.exception.DuplicateAccountException;
import com.swynex.banking.exception.InsufficientBalanceException;
import com.swynex.banking.exception.InvalidAmountException;
import com.swynex.banking.exception.ValidationException;
import com.swynex.banking.model.BankAccount;
import com.swynex.banking.model.Customer;
import com.swynex.banking.model.Transaction;
import com.swynex.banking.service.AccountService;
import com.swynex.banking.service.AuthenticationService;
import com.swynex.banking.util.ConsoleInput;
import com.swynex.banking.util.ConsolePrinter;

import java.util.List;

/**
 * Interactive console dashboard for an authenticated customer.
 */
public class CustomerMenu {
    private final AccountService accountService;
    private final AuthenticationService authService;
    private final ConsoleInput input;

    public CustomerMenu(AccountService accountService,
                        AuthenticationService authService,
                        ConsoleInput input) {
        this.accountService = accountService;
        this.authService = authService;
        this.input = input;
    }

    public void display(String accountNumber) {
        boolean loggedIn = true;
        while (loggedIn) {
            try {
                BankAccount account = accountService.findAccountByNumber(accountNumber);
                Customer customer = accountService.getCustomerForAccount(account);

                ConsolePrinter.printHeader("CUSTOMER DASHBOARD - Welcome, " + customer.getFullName());
                System.out.println("Account No: " + account.getAccountNumber()
                        + " | Type: " + account.getAccountType().getDisplayName()
                        + " | Status: " + account.getStatus());
                System.out.println(ConsolePrinter.SINGLE_LINE);
                System.out.println("1. View Account Details");
                System.out.println("2. Check Account Balance");
                System.out.println("3. Deposit Money");
                System.out.println("4. Withdraw Money");
                System.out.println("5. Transfer Money");
                System.out.println("6. View Transaction History");
                System.out.println("7. Change Password");
                System.out.println("8. Update Personal Details");
                System.out.println("9. Close Bank Account");
                System.out.println("10. Logout");
                System.out.println();

                int choice = input.readInt("Enter your choice: ");
                switch (choice) {
                    case 1 -> handleViewAccountDetails(account, customer);
                    case 2 -> handleCheckBalance(account);
                    case 3 -> handleDeposit(accountNumber);
                    case 4 -> handleWithdraw(accountNumber);
                    case 5 -> handleTransfer(accountNumber);
                    case 6 -> handleViewTransactionHistory(accountNumber);
                    case 7 -> handleChangePassword(accountNumber);
                    case 8 -> handleUpdatePersonalDetails(accountNumber, customer);
                    case 9 -> {
                        if (handleCloseAccount(accountNumber)) {
                            loggedIn = false;
                        }
                    }
                    case 10 -> {
                        ConsolePrinter.printInfo("You have been logged out securely.");
                        loggedIn = false;
                    }
                    default -> ConsolePrinter.printError("Invalid choice. Please select an option from 1 to 10.");
                }
            } catch (AccountNotFoundException ex) {
                ConsolePrinter.printError(ex.getMessage());
                loggedIn = false;
            } catch (ConsoleInput.InputEndException ex) {
                throw ex;
            } catch (Exception ex) {
                ConsolePrinter.printError("An unexpected error occurred: " + ex.getMessage());
            }
        }
    }

    private void handleViewAccountDetails(BankAccount account, Customer customer) {
        ConsolePrinter.printAccountDetails(customer, account);
    }

    private void handleCheckBalance(BankAccount account) {
        ConsolePrinter.printSubHeader("ACCOUNT BALANCE");
        System.out.println("Account Number      : " + account.getAccountNumber());
        System.out.println("Current Balance     : " + ConsolePrinter.formatCurrency(account.getBalance()));
        System.out.println("Withdrawable Amount : " + ConsolePrinter.formatCurrency(account.getAvailableWithdrawalBalance()));
        System.out.println("Account Policy      : " + account.getAccountRulesSummary());
        System.out.println(ConsolePrinter.SINGLE_LINE);
    }

    private void handleDeposit(String accountNumber) {
        ConsolePrinter.printSubHeader("DEPOSIT MONEY");
        double amount = input.readDouble("Enter deposit amount (Rs.): ");
        try {
            Transaction txn = accountService.deposit(accountNumber, amount);
            BankAccount updated = accountService.findAccountByNumber(accountNumber);
            ConsolePrinter.printSuccess("Deposit completed successfully.");
            ConsolePrinter.printTransactionReceipt(txn, updated.getBalance());
        } catch (InvalidAmountException | AccountNotFoundException | AccountBlockedException ex) {
            ConsolePrinter.printError(ex.getMessage());
        }
    }

    private void handleWithdraw(String accountNumber) {
        ConsolePrinter.printSubHeader("WITHDRAW MONEY");
        double amount = input.readDouble("Enter withdrawal amount (Rs.): ");
        try {
            Transaction txn = accountService.withdraw(accountNumber, amount);
            BankAccount updated = accountService.findAccountByNumber(accountNumber);
            ConsolePrinter.printSuccess("Withdrawal completed successfully.");
            ConsolePrinter.printTransactionReceipt(txn, updated.getBalance());
        } catch (InvalidAmountException | InsufficientBalanceException
                 | AccountNotFoundException | AccountBlockedException ex) {
            ConsolePrinter.printError(ex.getMessage());
        }
    }

    private void handleTransfer(String senderAccountNumber) {
        ConsolePrinter.printSubHeader("TRANSFER MONEY");
        String receiverAccountNumber = input.readLine("Enter receiver account number (8 digits): ");
        double amount = input.readDouble("Enter transfer amount (Rs.): ");

        if (!input.readConfirmation("Confirm transfer of " + ConsolePrinter.formatCurrency(amount)
                + " to account " + receiverAccountNumber + "?")) {
            ConsolePrinter.printInfo("Transfer cancelled by user.");
            return;
        }

        try {
            AccountService.TransferReceipt receipt =
                    accountService.transfer(senderAccountNumber, receiverAccountNumber, amount);
            BankAccount updatedSender = accountService.findAccountByNumber(senderAccountNumber);
            ConsolePrinter.printSuccess("Funds transferred successfully to " + receipt.getReceiverName() + ".");
            ConsolePrinter.printTransactionReceipt(receipt.getSenderTransaction(), updatedSender.getBalance());
        } catch (ValidationException | InvalidAmountException | InsufficientBalanceException
                 | AccountNotFoundException | AccountBlockedException ex) {
            ConsolePrinter.printError(ex.getMessage());
        }
    }

    private void handleViewTransactionHistory(String accountNumber) {
        ConsolePrinter.printSubHeader("TRANSACTION HISTORY");
        try {
            List<Transaction> history = accountService.getTransactionHistory(accountNumber);
            ConsolePrinter.printTransactionTable(history);
        } catch (AccountNotFoundException ex) {
            ConsolePrinter.printError(ex.getMessage());
        }
    }

    private void handleChangePassword(String accountNumber) {
        ConsolePrinter.printSubHeader("CHANGE PASSWORD");
        String currentPassword = input.readPassword("Enter current password: ");
        String newPassword = input.readPassword("Enter new password (min 6 chars, letter + digit): ");
        String confirmPassword = input.readPassword("Confirm new password: ");

        if (!newPassword.equals(confirmPassword)) {
            ConsolePrinter.printError("New password and confirmation do not match.");
            return;
        }

        try {
            authService.changePassword(accountNumber, currentPassword, newPassword);
            ConsolePrinter.printSuccess("Password changed successfully.");
        } catch (AccountNotFoundException | AccountBlockedException
                 | AuthenticationException | ValidationException ex) {
            ConsolePrinter.printError(ex.getMessage());
        }
    }

    private void handleUpdatePersonalDetails(String accountNumber, Customer currentCustomer) {
        ConsolePrinter.printSubHeader("UPDATE PERSONAL DETAILS");
        System.out.println("Press Enter to keep the current value shown in brackets.");

        String nameInput = input.readLine("Full Name [" + currentCustomer.getFullName() + "]: ");
        String fullName = nameInput.isEmpty() ? currentCustomer.getFullName() : nameInput;

        String ageInput = input.readLine("Age [" + currentCustomer.getAge() + "]: ");
        int age = currentCustomer.getAge();
        if (!ageInput.isEmpty()) {
            try {
                age = Integer.parseInt(ageInput);
            } catch (NumberFormatException ex) {
                ConsolePrinter.printError("Invalid age entered. Update cancelled.");
                return;
            }
        }

        String emailInput = input.readLine("Email [" + currentCustomer.getEmail() + "]: ");
        String email = emailInput.isEmpty() ? currentCustomer.getEmail() : emailInput;

        String mobileInput = input.readLine("Mobile Number [" + currentCustomer.getMobileNumber() + "]: ");
        String mobile = mobileInput.isEmpty() ? currentCustomer.getMobileNumber() : mobileInput;

        String addressInput = input.readLine("Address [" + currentCustomer.getAddress() + "]: ");
        String address = addressInput.isEmpty() ? currentCustomer.getAddress() : addressInput;

        try {
            accountService.updateCustomerDetails(accountNumber, fullName, age, email, mobile, address);
            ConsolePrinter.printSuccess("Personal details updated successfully.");
        } catch (AccountNotFoundException | AccountBlockedException
                 | ValidationException | DuplicateAccountException ex) {
            ConsolePrinter.printError(ex.getMessage());
        }
    }

    private boolean handleCloseAccount(String accountNumber) {
        ConsolePrinter.printSubHeader("CLOSE BANK ACCOUNT");
        System.out.println("Note: Account balance must be Rs. 0.00 before closing. Transaction history will be preserved.");
        if (!input.readConfirmation("Are you sure you want to permanently close account " + accountNumber + "?")) {
            ConsolePrinter.printInfo("Account closure cancelled.");
            return false;
        }

        try {
            accountService.closeAccount(accountNumber);
            ConsolePrinter.printSuccess("Account " + accountNumber + " has been closed. Logging out.");
            return true;
        } catch (AccountNotFoundException | AccountBlockedException | ValidationException ex) {
            ConsolePrinter.printError(ex.getMessage());
            return false;
        }
    }
}
