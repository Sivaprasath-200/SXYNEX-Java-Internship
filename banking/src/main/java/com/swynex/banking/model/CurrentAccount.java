package com.swynex.banking.model;

import com.swynex.banking.exception.InsufficientBalanceException;
import com.swynex.banking.exception.InvalidAmountException;

/**
 * Current account supporting regular transactions with a configurable minimum balance
 * and overdraft policy.
 */
public class CurrentAccount extends BankAccount {
    private static final long serialVersionUID = 1L;

    public static final double DEFAULT_MINIMUM_BALANCE = 0.00;
    public static final double DEFAULT_OVERDRAFT_LIMIT = 10000.00;

    private final double minimumBalance;
    private final double overdraftLimit;

    public CurrentAccount(String accountNumber, String customerId, double initialBalance, String passwordHash) {
        this(accountNumber, customerId, initialBalance, passwordHash,
                DEFAULT_MINIMUM_BALANCE, DEFAULT_OVERDRAFT_LIMIT);
    }

    public CurrentAccount(String accountNumber, String customerId, double initialBalance, String passwordHash,
                          double minimumBalance, double overdraftLimit) {
        super(accountNumber, customerId, initialBalance, passwordHash);
        this.minimumBalance = roundCurrency(Math.max(0.0, minimumBalance));
        this.overdraftLimit = roundCurrency(Math.max(0.0, overdraftLimit));
    }

    @Override
    public AccountType getAccountType() {
        return AccountType.CURRENT;
    }

    @Override
    public double getMinimumBalance() {
        return minimumBalance;
    }

    @Override
    public double getOverdraftLimit() {
        return overdraftLimit;
    }

    @Override
    public void withdraw(double amount) throws InvalidAmountException, InsufficientBalanceException {
        double validAmount = validatePositiveAmount(amount);
        double floorBalance = roundCurrency(minimumBalance - overdraftLimit);
        double projectedBalance = roundCurrency(getBalance() - validAmount);

        if (projectedBalance < floorBalance) {
            throw new InsufficientBalanceException(
                    String.format(
                            "Withdrawal exceeds available funds and overdraft limit. Balance: Rs. %,.2f, Overdraft Limit: Rs. %,.2f, Max Withdrawable: Rs. %,.2f.",
                            getBalance(), overdraftLimit, getAvailableWithdrawalBalance()));
        }

        deductBalance(validAmount);
    }

    @Override
    public String getAccountRulesSummary() {
        return String.format(
                "Minimum Balance: Rs. %,.2f | Overdraft Limit: Rs. %,.2f",
                minimumBalance, overdraftLimit);
    }
}
