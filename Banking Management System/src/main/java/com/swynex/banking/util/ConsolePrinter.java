package com.swynex.banking.util;

import com.swynex.banking.model.BankAccount;
import com.swynex.banking.model.Customer;
import com.swynex.banking.model.Transaction;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * Utility for consistent, professional console formatting and tables.
 */
public final class ConsolePrinter {
    public static final String DOUBLE_LINE = "================================================================================";
    public static final String SINGLE_LINE = "--------------------------------------------------------------------------------";
    public static final String SHORT_LINE = "========================================";

    private static final DateTimeFormatter DATE_TIME_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private ConsolePrinter() {
    }

    public static void printHeader(String title) {
        System.out.println();
        System.out.println(DOUBLE_LINE);
        System.out.println("  " + title);
        System.out.println(DOUBLE_LINE);
    }

    public static void printSubHeader(String title) {
        System.out.println();
        System.out.println(SINGLE_LINE);
        System.out.println("  " + title);
        System.out.println(SINGLE_LINE);
    }

    public static void printSuccess(String message) {
        System.out.println("[SUCCESS] " + message);
    }

    public static void printError(String message) {
        System.out.println("[ERROR] " + message);
    }

    public static void printInfo(String message) {
        System.out.println("[INFO] " + message);
    }

    public static String formatCurrency(double amount) {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.US);
        DecimalFormat formatter = new DecimalFormat("#,##0.00", symbols);
        if (amount < 0) {
            return "-Rs. " + formatter.format(Math.abs(amount));
        }
        return "Rs. " + formatter.format(amount);
    }

    public static String formatTimestamp(LocalDateTime timestamp) {
        return timestamp == null ? "-" : timestamp.format(DATE_TIME_FORMAT);
    }

    public static void printTransactionReceipt(Transaction transaction, double availableBalance) {
        System.out.println();
        System.out.println("Transaction ID : " + transaction.getTransactionId());
        System.out.println("Transaction    : " + transaction.getType());
        System.out.println("Amount         : " + formatCurrency(transaction.getAmount()));
        System.out.println("Account Number : " + transaction.getAccountNumber());
        System.out.println("Reference      : " + transaction.getAccountReference());
        System.out.println("Date & Time    : " + formatTimestamp(transaction.getTimestamp()));
        System.out.println("Status         : " + transaction.getStatus());
        System.out.println("Available Bal. : " + formatCurrency(availableBalance));
        System.out.println(SHORT_LINE);
    }

    public static void printAccountDetails(Customer customer, BankAccount account) {
        printSubHeader("ACCOUNT DETAILS");
        System.out.printf("Customer ID      : %s%n", customer.getCustomerId());
        System.out.printf("Account Number   : %s%n", account.getAccountNumber());
        System.out.printf("Account Type     : %s%n", account.getAccountType().getDisplayName());
        System.out.printf("Account Status   : %s%n", account.getStatus());
        System.out.printf("Full Name        : %s%n", customer.getFullName());
        System.out.printf("Age              : %d%n", customer.getAge());
        System.out.printf("Email Address    : %s%n", customer.getEmail());
        System.out.printf("Mobile Number    : %s%n", customer.getMobileNumber());
        System.out.printf("Address          : %s%n", customer.getAddress());
        System.out.printf("Current Balance  : %s%n", formatCurrency(account.getBalance()));
        System.out.printf("Withdrawable Bal.: %s%n", formatCurrency(account.getAvailableWithdrawalBalance()));
        System.out.printf("Account Rules    : %s%n", account.getAccountRulesSummary());
        System.out.printf("Opened On        : %s%n", formatTimestamp(account.getCreatedAt()));
        System.out.println(SINGLE_LINE);
    }

    public static void printTransactionTable(List<Transaction> transactions) {
        if (transactions == null || transactions.isEmpty()) {
            printInfo("No transactions found.");
            return;
        }

        System.out.println(DOUBLE_LINE);
        System.out.printf("%-10s %-10s %-18s %-14s %-19s %-10s %-12s%n",
                "TXN ID", "ACCOUNT", "TYPE", "AMOUNT", "DATE & TIME", "STATUS", "REFERENCE");
        System.out.println(SINGLE_LINE);

        for (Transaction txn : transactions) {
            System.out.printf("%-10s %-10s %-18s %-14s %-19s %-10s %-12s%n",
                    txn.getTransactionId(),
                    txn.getAccountNumber(),
                    txn.getType(),
                    formatCurrency(txn.getAmount()),
                    formatTimestamp(txn.getTimestamp()),
                    txn.getStatus(),
                    truncate(txn.getAccountReference(), 16));
            System.out.printf("           Description: %s | Balance After: %s%n",
                    txn.getDescription(), formatCurrency(txn.getBalanceAfter()));
        }
        System.out.println(DOUBLE_LINE);
    }

    public static void printAccountsTable(List<BankAccount> accounts, java.util.Map<String, Customer> customerMap) {
        if (accounts == null || accounts.isEmpty()) {
            printInfo("No customer accounts found.");
            return;
        }

        System.out.println(DOUBLE_LINE);
        System.out.printf("%-10s %-10s %-22s %-10s %-15s %-10s%n",
                "ACC NO", "CUST ID", "CUSTOMER NAME", "TYPE", "BALANCE", "STATUS");
        System.out.println(SINGLE_LINE);

        for (BankAccount account : accounts) {
            Customer customer = customerMap.get(account.getCustomerId());
            String name = customer != null ? customer.getFullName() : "Unknown";
            System.out.printf("%-10s %-10s %-22s %-10s %-15s %-10s%n",
                    account.getAccountNumber(),
                    account.getCustomerId(),
                    truncate(name, 22),
                    account.getAccountType(),
                    formatCurrency(account.getBalance()),
                    account.getStatus());
        }
        System.out.println(DOUBLE_LINE);
    }

    private static String truncate(String text, int maxLength) {
        if (text == null) {
            return "";
        }
        if (text.length() <= maxLength) {
            return text;
        }
        return text.substring(0, maxLength - 3) + "...";
    }
}
