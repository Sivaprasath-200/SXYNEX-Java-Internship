package com.swynex.banking;

import com.swynex.banking.exception.AccountBlockedException;
import com.swynex.banking.exception.AccountNotFoundException;
import com.swynex.banking.exception.AuthenticationException;
import com.swynex.banking.exception.DuplicateAccountException;
import com.swynex.banking.exception.InsufficientBalanceException;
import com.swynex.banking.exception.InvalidAmountException;
import com.swynex.banking.exception.ValidationException;
import com.swynex.banking.model.AccountStatus;
import com.swynex.banking.model.AccountType;
import com.swynex.banking.model.BankAccount;
import com.swynex.banking.model.Customer;
import com.swynex.banking.model.Transaction;
import com.swynex.banking.model.TransactionType;
import com.swynex.banking.service.AccountService;
import com.swynex.banking.service.AuthenticationService;
import com.swynex.banking.service.BankingService;
import com.swynex.banking.util.FileStorage;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Comprehensive verification suite for the SWYNEX Banking Management System.
 */
public class BankingSystemTest {
    private static int passed = 0;

    public static void main(String[] args) throws Exception {
        Path tempDir = Files.createTempDirectory("swynex-banking-test-");
        Path dataFile = tempDir.resolve("bank_data.dat");

        try {
            runAllTests(dataFile);
            System.out.println("ALL " + passed + " TEST SCENARIOS PASSED SUCCESSFULLY.");
        } finally {
            Files.deleteIfExists(dataFile);
            Files.deleteIfExists(Path.of(dataFile + ".bak"));
            Files.deleteIfExists(Path.of(dataFile + ".tmp"));
            Files.deleteIfExists(tempDir);
        }
    }

    private static void runAllTests(Path dataFile) throws Exception {
        FileStorage storage = new FileStorage(dataFile);
        BankingService bankingService = new BankingService(storage);
        AccountService accountService = new AccountService(bankingService);
        AuthenticationService authService = new AuthenticationService(bankingService);

        // 1. Successful account registration (Savings & Current)
        BankAccount aliceSavings = accountService.registerAccount(
                "Alice Sharma", 24, "alice@swynex.com", "9876543210",
                "12 MG Road, Bengaluru", AccountType.SAVINGS, 5000.00, "Alice123");
        BankAccount bobCurrent = accountService.registerAccount(
                "Bob Verma", 29, "bob@swynex.com", "9876543211",
                "45 Park Street, Kolkata", AccountType.CURRENT, 2000.00, "BobPass1");
        assertTrue(aliceSavings.getAccountNumber().equals("10000001"), "First account number should be 10000001");
        assertTrue(bobCurrent.getAccountNumber().equals("10000002"), "Second account number should be 10000002");
        assertTrue(!aliceSavings.getPasswordHash().contains("Alice123"), "Password must be hashed, not plain text");
        pass("1. Successful account registration");

        // 2. Duplicate registration & underage rejection
        assertThrows(DuplicateAccountException.class, () ->
                accountService.registerAccount(
                        "Alice Duplicate", 25, "ALICE@swynex.com", "9876543219",
                        "99 Residency Road", AccountType.SAVINGS, 2000.00, "Pass1234"));
        assertThrows(ValidationException.class, () ->
                accountService.registerAccount(
                        "Young User", 17, "young@swynex.com", "9876543218",
                        "10 Gandhi Nagar", AccountType.SAVINGS, 2000.00, "Pass1234"));
        pass("2. Duplicate registration and minimum age validation");

        // 3. Successful customer login
        BankAccount loggedInAlice = authService.loginCustomer("10000001", "Alice123");
        assertTrue(loggedInAlice.getAccountNumber().equals("10000001"), "Customer login succeeds");
        pass("3. Successful customer login");

        // 4. Invalid password rejection & lockout after 3 failed attempts
        assertThrows(AuthenticationException.class, () -> authService.loginCustomer("10000002", "Wrong1"));
        assertThrows(AuthenticationException.class, () -> authService.loginCustomer("10000002", "Wrong2"));
        assertThrows(AccountBlockedException.class, () -> authService.loginCustomer("10000002", "Wrong3"));
        assertTrue(accountService.findAccountByNumber("10000002").getStatus() == AccountStatus.BLOCKED,
                "Account should be blocked after 3 failed login attempts");
        pass("4. Invalid password rejection and lockout");

        // 5. Admin login & unblock account
        assertTrue(authService.loginAdmin("admin", "Swynex@123"), "Default demo admin login succeeds");
        assertTrue(!authService.loginAdmin("admin", "wrongpass"), "Invalid admin password rejected");
        accountService.unblockAccount("10000002");
        assertTrue(accountService.findAccountByNumber("10000002").getStatus() == AccountStatus.ACTIVE,
                "Admin unblock restores ACTIVE status");
        pass("5. Admin authentication and account unblock");

        // 6. Successful deposit & invalid amount rejection
        accountService.deposit("10000001", 2500.00);
        assertEquals(7500.00, accountService.findAccountByNumber("10000001").getBalance(), "Deposit updates balance");
        assertThrows(InvalidAmountException.class, () -> accountService.deposit("10000001", 0));
        assertThrows(InvalidAmountException.class, () -> accountService.deposit("10000001", -500));
        pass("6. Successful deposit and invalid amount rejection");

        // 7. Successful withdrawal & insufficient balance handling (Savings min balance & Current overdraft)
        accountService.withdraw("10000001", 1500.00);
        assertEquals(6000.00, accountService.findAccountByNumber("10000001").getBalance(), "Savings withdrawal updates balance");
        // Attempt to breach Rs. 1,000 minimum balance on Savings (6000 - 5500 = 500 < 1000)
        assertThrows(InsufficientBalanceException.class, () -> accountService.withdraw("10000001", 5500.00));
        // Current account overdraft test: 2000 - 7000 = -5000 (within Rs. 10,000 overdraft)
        accountService.withdraw("10000002", 7000.00);
        assertEquals(-5000.00, accountService.findAccountByNumber("10000002").getBalance(), "Current overdraft withdrawal allowed");
        assertThrows(InsufficientBalanceException.class, () -> accountService.withdraw("10000002", 6000.00));
        pass("7. Successful withdrawal and polymorphic insufficient balance handling");

        // 8. Successful fund transfer & invalid receiver handling
        accountService.transfer("10000001", "10000002", 3000.00);
        assertEquals(3000.00, accountService.findAccountByNumber("10000001").getBalance(), "Sender balance deducted");
        assertEquals(-2000.00, accountService.findAccountByNumber("10000002").getBalance(), "Receiver balance credited");
        assertThrows(AccountNotFoundException.class, () -> accountService.transfer("10000001", "99999999", 100.00));
        assertThrows(ValidationException.class, () -> accountService.transfer("10000001", "10000001", 100.00));
        pass("8. Successful fund transfer and invalid receiver rejection");

        // 9. Blocked account restrictions & atomic transfer rejection when receiver is blocked
        accountService.blockAccount("10000002");
        assertThrows(AccountBlockedException.class, () -> accountService.deposit("10000002", 100.00));
        assertThrows(AccountBlockedException.class, () -> accountService.transfer("10000001", "10000002", 500.00));
        assertEquals(3000.00, accountService.findAccountByNumber("10000001").getBalance(),
                "Sender balance must remain untouched if receiver is blocked");
        accountService.unblockAccount("10000002");
        pass("9. Blocked account restrictions and atomic transfer safety");

        // 10. Transaction history display & types
        List<Transaction> aliceHistory = accountService.getTransactionHistory("10000001");
        assertTrue(aliceHistory.size() == 4, "Alice should have 4 transactions (opening, deposit, withdrawal, transfer sent)");
        assertTrue(aliceHistory.get(3).getType() == TransactionType.TRANSFER_SENT, "Last txn is TRANSFER_SENT");
        List<Transaction> bobHistory = accountService.getTransactionHistory("10000002");
        assertTrue(bobHistory.get(bobHistory.size() - 1).getType() == TransactionType.TRANSFER_RECEIVED,
                "Bob received TRANSFER_RECEIVED");
        pass("10. Chronological transaction history");

        // 11. Password change
        authService.changePassword("10000001", "Alice123", "AliceNew99");
        assertThrows(AuthenticationException.class, () -> authService.loginCustomer("10000001", "Alice123"));
        authService.loginCustomer("10000001", "AliceNew99");
        pass("11. Password change verification");

        // 12. Admin search & aggregation metrics
        List<BankAccount> searchMatches = accountService.searchAccountsByCustomerName("alice");
        assertTrue(searchMatches.size() == 1, "Search by name returns Alice");
        Customer aliceCustomer = accountService.getCustomerForAccount(searchMatches.get(0));
        assertTrue(aliceCustomer.getFullName().equals("Alice Sharma"), "Customer name matches");
        assertTrue(accountService.getTotalCustomerCount() == 2, "Total customers = 2");
        assertEquals(1000.00, accountService.getTotalBankDeposits(), "Total bank deposits = 3000 + (-2000) = 1000");
        pass("12. Admin search and bank totals");

        // 13. Data persistence across application restart
        BankingService restartedService = new BankingService(new FileStorage(dataFile));
        AccountService restartedAccounts = new AccountService(restartedService);
        AuthenticationService restartedAuth = new AuthenticationService(restartedService);

        assertEquals(3000.00, restartedAccounts.findAccountByNumber("10000001").getBalance(),
                "Persisted balance restored after restart");
        assertTrue(restartedAccounts.getTransactionHistory("10000001").size() == 4,
                "Persisted transaction history restored after restart");
        restartedAuth.loginCustomer("10000001", "AliceNew99");
        pass("13. Data persistence across application restart");

        // 14. Account closure rules (reject non-zero balance, allow zero balance, preserve history)
        assertThrows(ValidationException.class, () -> restartedAccounts.closeAccount("10000001"));
        restartedAccounts.deposit("10000002", 2000.00); // settles -2000 overdraft to 0.00
        restartedAccounts.closeAccount("10000002");
        assertTrue(restartedAccounts.findAccountByNumber("10000002").getStatus() == AccountStatus.CLOSED,
                "Zero-balance account closed cleanly");
        assertTrue(!restartedAccounts.getTransactionHistory("10000002").isEmpty(),
                "Transaction records preserved after closure");
        pass("14. Account closure validation and history preservation");
    }

    private static void pass(String label) {
        passed++;
        System.out.println("[PASS] " + label);
    }

    private static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError("Assertion failed: " + message);
        }
    }

    private static void assertEquals(double expected, double actual, String message) {
        if (Math.abs(expected - actual) > 0.005) {
            throw new AssertionError(message + " | Expected: " + expected + ", Actual: " + actual);
        }
    }

    @FunctionalInterface
    private interface ThrowingAction {
        void run() throws Exception;
    }

    private static <T extends Throwable> void assertThrows(Class<T> expectedType, ThrowingAction action) {
        try {
            action.run();
        } catch (Throwable ex) {
            if (expectedType.isInstance(ex)) {
                return;
            }
            throw new AssertionError("Expected " + expectedType.getSimpleName()
                    + " but caught " + ex.getClass().getSimpleName() + ": " + ex.getMessage(), ex);
        }
        throw new AssertionError("Expected " + expectedType.getSimpleName() + " to be thrown, but nothing was thrown.");
    }
}
