package com.swynex.banking.menu;

import com.swynex.banking.exception.AccountNotFoundException;
import com.swynex.banking.exception.ValidationException;
import com.swynex.banking.model.AccountStatus;
import com.swynex.banking.model.BankAccount;
import com.swynex.banking.model.Customer;
import com.swynex.banking.model.Transaction;
import com.swynex.banking.service.AccountService;
import com.swynex.banking.util.ConsoleInput;
import com.swynex.banking.util.ConsolePrinter;

import java.util.List;

/**
 * Interactive console dashboard for bank administrators.
 */
public class AdminMenu {
    private final AccountService accountService;
    private final ConsoleInput input;

    public AdminMenu(AccountService accountService, ConsoleInput input) {
        this.accountService = accountService;
        this.input = input;
    }

    public void display() {
        boolean loggedIn = true;
        while (loggedIn) {
            try {
                ConsolePrinter.printHeader("ADMIN DASHBOARD - SWYNEX BANKING SYSTEM");
                System.out.println("1. View All Customer Accounts");
                System.out.println("2. Search Account by Account Number");
                System.out.println("3. Search Customers by Name");
                System.out.println("4. View Total Bank Deposits");
                System.out.println("5. View Total Number of Customers");
                System.out.println("6. View All Transactions");
                System.out.println("7. Block or Unblock Customer Account");
                System.out.println("8. Logout");
                System.out.println();

                int choice = input.readInt("Enter your choice: ");
                switch (choice) {
                    case 1 -> handleViewAllAccounts();
                    case 2 -> handleSearchByAccountNumber();
                    case 3 -> handleSearchByCustomerName();
                    case 4 -> handleViewTotalDeposits();
                    case 5 -> handleViewTotalCustomers();
                    case 6 -> handleViewAllTransactions();
                    case 7 -> handleBlockOrUnblockAccount();
                    case 8 -> {
                        ConsolePrinter.printInfo("Admin logged out successfully.");
                        loggedIn = false;
                    }
                    default -> ConsolePrinter.printError("Invalid choice. Please select an option from 1 to 8.");
                }
            } catch (ConsoleInput.InputEndException ex) {
                throw ex;
            } catch (Exception ex) {
                ConsolePrinter.printError("An unexpected error occurred: " + ex.getMessage());
            }
        }
    }

    private void handleViewAllAccounts() {
        ConsolePrinter.printSubHeader("ALL CUSTOMER ACCOUNTS");
        List<BankAccount> accounts = accountService.getAllAccounts();
        ConsolePrinter.printAccountsTable(accounts, accountService.getCustomerMap());
    }

    private void handleSearchByAccountNumber() {
        ConsolePrinter.printSubHeader("SEARCH ACCOUNT BY ACCOUNT NUMBER");
        String accountNumber = input.readLine("Enter 8-digit account number: ");
        try {
            BankAccount account = accountService.findAccountByNumber(accountNumber);
            Customer customer = accountService.getCustomerForAccount(account);
            ConsolePrinter.printAccountDetails(customer, account);
        } catch (AccountNotFoundException ex) {
            ConsolePrinter.printError(ex.getMessage());
        }
    }

    private void handleSearchByCustomerName() {
        ConsolePrinter.printSubHeader("SEARCH CUSTOMERS BY NAME");
        String query = input.readLine("Enter full or partial customer name: ");
        try {
            List<BankAccount> matches = accountService.searchAccountsByCustomerName(query);
            ConsolePrinter.printAccountsTable(matches, accountService.getCustomerMap());
        } catch (ValidationException ex) {
            ConsolePrinter.printError(ex.getMessage());
        }
    }

    private void handleViewTotalDeposits() {
        ConsolePrinter.printSubHeader("TOTAL BANK DEPOSITS");
        double totalDeposits = accountService.getTotalBankDeposits();
        System.out.println("Total Active & Blocked Account Balances: "
                + ConsolePrinter.formatCurrency(totalDeposits));
        System.out.println(ConsolePrinter.SINGLE_LINE);
    }

    private void handleViewTotalCustomers() {
        ConsolePrinter.printSubHeader("TOTAL NUMBER OF CUSTOMERS");
        System.out.println("Total Registered Customers: " + accountService.getTotalCustomerCount());
        System.out.println(ConsolePrinter.SINGLE_LINE);
    }

    private void handleViewAllTransactions() {
        ConsolePrinter.printSubHeader("ALL BANK TRANSACTIONS");
        List<Transaction> transactions = accountService.getAllTransactions();
        ConsolePrinter.printTransactionTable(transactions);
    }

    private void handleBlockOrUnblockAccount() {
        ConsolePrinter.printSubHeader("BLOCK / UNBLOCK CUSTOMER ACCOUNT");
        String accountNumber = input.readLine("Enter 8-digit account number: ");
        try {
            BankAccount account = accountService.findAccountByNumber(accountNumber);
            System.out.println("Current Account Status: " + account.getStatus());

            if (account.getStatus() == AccountStatus.CLOSED) {
                ConsolePrinter.printError("Closed accounts cannot be blocked or unblocked.");
                return;
            }

            System.out.println("1. Block Account");
            System.out.println("2. Unblock Account");
            int action = input.readInt("Choose action: ");

            if (action == 1) {
                if (input.readConfirmation("Confirm blocking account " + accountNumber + "?")) {
                    accountService.blockAccount(accountNumber);
                    ConsolePrinter.printSuccess("Account " + accountNumber + " has been BLOCKED.");
                } else {
                    ConsolePrinter.printInfo("Action cancelled.");
                }
            } else if (action == 2) {
                if (input.readConfirmation("Confirm unblocking account " + accountNumber + "?")) {
                    accountService.unblockAccount(accountNumber);
                    ConsolePrinter.printSuccess("Account " + accountNumber + " has been UNBLOCKED and is now ACTIVE.");
                } else {
                    ConsolePrinter.printInfo("Action cancelled.");
                }
            } else {
                ConsolePrinter.printError("Invalid action selected.");
            }
        } catch (AccountNotFoundException | ValidationException ex) {
            ConsolePrinter.printError(ex.getMessage());
        }
    }
}
