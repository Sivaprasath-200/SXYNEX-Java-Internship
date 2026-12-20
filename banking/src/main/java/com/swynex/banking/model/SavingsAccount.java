package com.swynex.banking.model;

import com.swynex.banking.exception.InsufficientBalanceException;
import com.swynex.banking.exception.InvalidAmountException;

/**
 * Savings account enforcing a minimum balance and per-transaction withdrawal limit.
 */
public class SavingsAccount extends BankAccount {
    private static final long serialVersionUID = 1L;

    public static final double MINIMUM_BALANCE = 1000.00;
    public static final double MAX_SINGLE_WITHDRAWAL = 50000.00;

    public SavingsAccount(String accountNumber, String customerId, double initialBalance, String passwordHash) {
        super(accountNumber, customerId, initialBalance, passwordHash);
    }

    @Override
    public AccountType getAccountType() {
        return AccountType.SAVINGS;
    }

    @Override
    public double getMinimumBalance() {
        return MINIMUM_BALANCE;
    }

    @Override
    public double getOverdraftLimit() {
        return 0.0;
    }

    @Override
    public void withdraw(double amount) throws InvalidAmountException, InsufficientBalanceException {
        double validAmount = validatePositiveAmount(amount);

        if (validAmount > MAX_SINGLE_WITHDRAWAL) {
            throw new InvalidAmountException(
                    String.format("Savings Account single withdrawal limit is Rs. %,.2f.", MAX_SINGLE_WITHDRAWAL));
        }

        double projectedBalance = roundCurrency(getBalance() - validAmount);
        if (projectedBalance < MINIMUM_BALANCE) {
            throw new InsufficientBalanceException(
                    String.format(
                            "Insufficient withdrawable funds. Available Balance: Rs. %,.2f, Minimum Balance Required: Rs. %,.2f, Max Withdrawable: Rs. %,.2f.",
                            getBalance(), MINIMUM_BALANCE, getAvailableWithdrawalBalance()));
        }

        deductBalance(validAmount);
    }

    @Override
    public String getAccountRulesSummary() {
        return String.format(
                "Minimum Balance: Rs. %,.2f | Max Single Withdrawal: Rs. %,.2f | Overdraft: Not Allowed",
                MINIMUM_BALANCE, MAX_SINGLE_WITHDRAWAL);
    }
}
