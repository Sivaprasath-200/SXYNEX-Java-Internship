package com.swynex.banking.service;

import com.swynex.banking.exception.AccountBlockedException;
import com.swynex.banking.exception.AccountNotFoundException;
import com.swynex.banking.exception.AuthenticationException;
import com.swynex.banking.exception.ValidationException;
import com.swynex.banking.model.AccountStatus;
import com.swynex.banking.model.BankAccount;
import com.swynex.banking.util.InputValidator;
import com.swynex.banking.util.PasswordHasher;

/**
 * Handles customer and administrator authentication, failed login attempt lockouts,
 * and password rotation.
 */
public class AuthenticationService {
    public static final int MAX_FAILED_LOGIN_ATTEMPTS = 3;

    private static final String DEFAULT_DEMO_ADMIN_USER = "admin";
    private static final String DEFAULT_DEMO_ADMIN_KEY = "Swynex@123";

    private final BankingService bankingService;
    private final String adminUsername;
    private final String adminPasswordHash;

    public AuthenticationService(BankingService bankingService) {
        this.bankingService = bankingService;
        String envUser = System.getenv("SWYNEX_ADMIN_USER");
        String envPass = System.getenv("SWYNEX_ADMIN_PASSWORD");

        this.adminUsername = (envUser != null && !envUser.isBlank())
                ? envUser.trim()
                : DEFAULT_DEMO_ADMIN_USER;
        String initialAdminSecret = (envPass != null && !envPass.isBlank())
                ? envPass
                : DEFAULT_DEMO_ADMIN_KEY;
        this.adminPasswordHash = PasswordHasher.hashPassword(initialAdminSecret);
    }

    /**
     * Authenticates a customer by account number and password.
     * Locks the account after {@value #MAX_FAILED_LOGIN_ATTEMPTS} consecutive failed attempts.
     */
    public BankAccount loginCustomer(String accountNumber, String password)
            throws ValidationException, AccountNotFoundException, AccountBlockedException, AuthenticationException {

        String cleanAccountNumber = InputValidator.validateAccountNumber(accountNumber);
        if (password == null || password.isEmpty()) {
            throw new AuthenticationException("Password cannot be empty.");
        }

        BankAccount account = bankingService.getAccount(cleanAccountNumber);

        if (account.getStatus() == AccountStatus.CLOSED) {
            throw new AuthenticationException("This account has been closed and can no longer be accessed.");
        }
        if (account.getStatus() == AccountStatus.BLOCKED) {
            throw new AccountBlockedException(
                    "This account is blocked due to security lock or administrative action. Please contact an administrator.");
        }

        if (!PasswordHasher.verifyPassword(password, account.getPasswordHash())) {
            account.incrementFailedLoginAttempts();
            int attemptsUsed = account.getFailedLoginAttempts();
            if (attemptsUsed >= MAX_FAILED_LOGIN_ATTEMPTS) {
                account.setStatus(AccountStatus.BLOCKED);
                bankingService.saveState();
                throw new AccountBlockedException(
                        "Account has been blocked after " + MAX_FAILED_LOGIN_ATTEMPTS + " consecutive failed login attempts.");
            }
            bankingService.saveState();
            int remaining = MAX_FAILED_LOGIN_ATTEMPTS - attemptsUsed;
            throw new AuthenticationException(
                    "Invalid password. Remaining attempts before account lock: " + remaining);
        }

        if (account.getFailedLoginAttempts() > 0) {
            account.resetFailedLoginAttempts();
            bankingService.saveState();
        }

        return account;
    }

    /**
     * Changes the password for an active customer account after verifying the current password.
     */
    public void changePassword(String accountNumber, String currentPassword, String newPassword)
            throws AccountNotFoundException, AccountBlockedException, AuthenticationException, ValidationException {

        BankAccount account = bankingService.getAccount(accountNumber);
        if (account.getStatus() == AccountStatus.BLOCKED) {
            throw new AccountBlockedException("Cannot change password for a blocked account.");
        }
        if (account.getStatus() == AccountStatus.CLOSED) {
            throw new AuthenticationException("Cannot change password for a closed account.");
        }

        if (!PasswordHasher.verifyPassword(currentPassword, account.getPasswordHash())) {
            throw new AuthenticationException("Current password is incorrect.");
        }

        String validNewPassword = InputValidator.validatePassword(newPassword);
        if (validNewPassword.equals(currentPassword)) {
            throw new ValidationException("New password must be different from the current password.");
        }

        account.setPasswordHash(PasswordHasher.hashPassword(validNewPassword));
        bankingService.saveState();
    }

    /**
     * Authenticates an administrator using hashed credentials.
     */
    public boolean loginAdmin(String username, String password) {
        if (username == null || password == null) {
            return false;
        }
        return adminUsername.equals(username.trim())
                && PasswordHasher.verifyPassword(password, adminPasswordHash);
    }
}
