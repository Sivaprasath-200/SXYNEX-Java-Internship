package com.swynex.banking.menu;

import com.swynex.banking.exception.AccountBlockedException;
import com.swynex.banking.exception.AccountNotFoundException;
import com.swynex.banking.exception.AuthenticationException;
import com.swynex.banking.exception.DuplicateAccountException;
import com.swynex.banking.exception.InvalidAmountException;
import com.swynex.banking.exception.ValidationException;
import com.swynex.banking.model.AccountType;
import com.swynex.banking.model.BankAccount;
import com.swynex.banking.model.CurrentAccount;
import com.swynex.banking.model.SavingsAccount;
import com.swynex.banking.service.AccountService;
import com.swynex.banking.service.AuthenticationService;
import com.swynex.banking.util.ConsoleInput;
import com.swynex.banking.util.ConsolePrinter;

/**
 * Top-level console menu handling registration, customer/admin login,
 * application overview, and exit.
 */
public class MainMenu {
    private final AccountService accountService;
    private final AuthenticationService authService;
    private final ConsoleInput input;
    private final CustomerMenu customerMenu;
    private final AdminMenu adminMenu;

    public MainMenu(AccountService accountService,
                    AuthenticationService authService,
                    ConsoleInput input) {
        this.accountService = accountService;
        this.authService = authService;
        this.input = input;
        this.customerMenu = new CustomerMenu(accountService, authService, input);
        this.adminMenu = new AdminMenu(accountService, input);
    }

    public void start() {
        boolean running = true;
        while (running) {
            try {
                ConsolePrinter.printHeader("SWYNEX BANKING MANAGEMENT SYSTEM");
                System.out.println("1. Create New Account");
                System.out.println("2. Customer Login");
                System.out.println("3. Admin Login");
                System.out.println("4. About the Application");
                System.out.println("5. Exit");
                System.out.println();

                int choice = input.readInt("Enter your choice: ");
                switch (choice) {
                    case 1 -> handleAccountRegistration();
                    case 2 -> handleCustomerLogin();
                    case 3 -> handleAdminLogin();
                    case 4 -> handleAboutApplication();
                    case 5 -> {
                        ConsolePrinter.printInfo("Thank you for banking with SWYNEX Technologies. Goodbye!");
                        running = false;
                    }
                    default -> ConsolePrinter.printError("Invalid choice. Please enter a number from 1 to 5.");
                }
            } catch (ConsoleInput.InputEndException ex) {
                ConsolePrinter.printInfo("Input stream closed. Exiting application.");
                running = false;
            } catch (Exception ex) {
                ConsolePrinter.printError("Unexpected error: " + ex.getMessage());
            }
        }
    }

    private void handleAccountRegistration() {
        ConsolePrinter.printSubHeader("CREATE NEW BANK ACCOUNT");

        String fullName = input.readLine("Full Name               : ");
        int age = input.readInt("Age (minimum 18)        : ");
        String email = input.readLine("Email Address           : ");
        String mobile = input.readLine("Mobile Number (10 digit): ");
        String address = input.readLine("Residential Address     : ");

        System.out.println();
        System.out.println("Select Account Type:");
        System.out.printf("1. Savings Account (Min Balance: Rs. %,.2f | Max Withdrawal: Rs. %,.2f)%n",
                SavingsAccount.MINIMUM_BALANCE, SavingsAccount.MAX_SINGLE_WITHDRAWAL);
        System.out.printf("2. Current Account (Min Balance: Rs. %,.2f | Overdraft Limit: Rs. %,.2f)%n",
                CurrentAccount.DEFAULT_MINIMUM_BALANCE, CurrentAccount.DEFAULT_OVERDRAFT_LIMIT);
        int typeChoice = input.readInt("Enter account type choice (1 or 2): ");

        AccountType accountType;
        if (typeChoice == 1) {
            accountType = AccountType.SAVINGS;
        } else if (typeChoice == 2) {
            accountType = AccountType.CURRENT;
        } else {
            ConsolePrinter.printError("Invalid account type selection. Registration cancelled.");
            return;
        }

        double initialDeposit = input.readDouble("Initial Deposit (Rs.)   : ");
        String password = input.readPassword("Create Login Password   : ");
        String confirmPassword = input.readPassword("Confirm Login Password  : ");

        if (!password.equals(confirmPassword)) {
            ConsolePrinter.printError("Passwords do not match. Registration cancelled.");
            return;
        }

        try {
            BankAccount created = accountService.registerAccount(
                    fullName, age, email, mobile, address, accountType, initialDeposit, password);

            ConsolePrinter.printSuccess("Bank account created successfully!");
            System.out.println(ConsolePrinter.SHORT_LINE);
            System.out.println("Customer ID    : " + created.getCustomerId());
            System.out.println("Account Number : " + created.getAccountNumber());
            System.out.println("Account Type   : " + created.getAccountType().getDisplayName());
            System.out.println("Initial Balance: " + ConsolePrinter.formatCurrency(created.getBalance()));
            System.out.println("Account Status : " + created.getStatus());
            System.out.println(ConsolePrinter.SHORT_LINE);
            ConsolePrinter.printInfo("Please save your Account Number (" + created.getAccountNumber() + ") for login.");
        } catch (ValidationException | DuplicateAccountException | InvalidAmountException ex) {
            ConsolePrinter.printError(ex.getMessage());
        }
    }

    private void handleCustomerLogin() {
        ConsolePrinter.printSubHeader("CUSTOMER LOGIN");
        String accountNumber = input.readLine("Account Number : ");
        String password = input.readPassword("Password       : ");

        try {
            BankAccount account = authService.loginCustomer(accountNumber, password);
            ConsolePrinter.printSuccess("Login successful.");
            customerMenu.display(account.getAccountNumber());
        } catch (ValidationException | AccountNotFoundException
                 | AccountBlockedException | AuthenticationException ex) {
            ConsolePrinter.printError(ex.getMessage());
        }
    }

    private void handleAdminLogin() {
        ConsolePrinter.printSubHeader("ADMIN LOGIN");
        String username = input.readLine("Admin Username : ");
        String password = input.readPassword("Admin Password : ");

        if (authService.loginAdmin(username, password)) {
            ConsolePrinter.printSuccess("Administrator login successful.");
            adminMenu.display();
        } else {
            ConsolePrinter.printError("Invalid administrator credentials.");
        }
    }

    private void handleAboutApplication() {
        ConsolePrinter.printSubHeader("ABOUT SWYNEX BANKING MANAGEMENT SYSTEM");
        System.out.println("Project Name : SWYNEX-Banking-Management-System");
        System.out.println("Version      : 1.0.0 (Core Java 17 Console Application)");
        System.out.println("Program      : SWYNEX Technologies Java Developer Internship - Task 1");
        System.out.println();
        System.out.println("Key Capabilities:");
        System.out.println("- Savings & Current Accounts with polymorphic transaction rules");
        System.out.println("- PBKDF2WithHmacSHA256 salted password hashing & failed-attempt lockout");
        System.out.println("- Atomic fund transfers with automatic rollback safety");
        System.out.println("- Complete chronological transaction history & receipts");
        System.out.println("- Local persistent storage with backup & corruption recovery");
        System.out.println("- Separate Customer and Administrator dashboards");
        System.out.println(ConsolePrinter.SINGLE_LINE);
    }
}
