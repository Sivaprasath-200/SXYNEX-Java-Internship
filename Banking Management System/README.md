# SWYNEX-Banking-Management-System

A complete, menu-driven Core Java 17 console banking application developed for **SWYNEX Technologies – Java Developer Internship (Task 1: Java Fundamentals Application)**.

---

## 1. Project Overview

**SWYNEX Banking Management System** simulates a real-world retail banking platform in the terminal. Customers can open Savings or Current accounts, log in securely with PBKDF2-hashed credentials, deposit and withdraw funds under account-specific polymorphic rules, perform atomic fund transfers, inspect chronological transaction statements, update personal details, rotate passwords, and close zero-balance accounts. Administrators have a separate dashboard to inspect accounts, search customers, audit all transactions, view bank-wide deposit metrics, and block or unblock accounts.

All banking records are persisted locally using atomic object serialization with automatic backup recovery, so data survives application restarts with zero external database or internet dependencies.

---

## 2. Objectives

- Build a clean, modular, object-oriented Core Java console application without external frameworks or paid APIs.
- Apply encapsulation, inheritance, abstraction, and runtime polymorphism to model real banking accounts and rules.
- Protect sensitive credentials using salted `PBKDF2WithHmacSHA256` hashing and consecutive failed-login lockouts.
- Guarantee atomic fund transfers and safe file persistence against crashes or corrupted storage files.
- Provide a professional, user-friendly terminal interface that handles invalid inputs gracefully.

---

## 3. Features

### Main Menu
1. Create New Account
2. Customer Login
3. Admin Login
4. About the Application
5. Exit

### Account Registration & Security
- Automatic sequential Customer ID (`CUST1001+`), Account Number (`10000001+`), and Transaction ID (`TXN10001+`) generation.
- Full input validation (name, age >= 18, email format, 10-digit mobile number, address, password strength, positive deposit amounts).
- Duplicate email registration prevention.
- Salted `PBKDF2WithHmacSHA256` password hashing (65,536 iterations, 256-bit key, 16-byte random salt).
- Automatic account lock after 3 consecutive failed customer login attempts.

### Customer Dashboard
1. View Account Details
2. Check Account Balance (including withdrawable balance and active account rules)
3. Deposit Money (with formatted receipt)
4. Withdraw Money (enforcing account-specific rules and throwing `InsufficientBalanceException`)
5. Transfer Money (atomic sender debit + receiver credit with rollback on failure)
6. View Transaction History (chronological table covering `DEPOSIT`, `WITHDRAWAL`, `TRANSFER_SENT`, `TRANSFER_RECEIVED`)
7. Change Password
8. Update Personal Details
9. Close Bank Account (blocked if balance is non-zero; preserves transaction history)
10. Logout

### Account Types
- **Savings Account (`SavingsAccount`)**
  - Minimum balance: `Rs. 1,000.00`
  - Maximum single withdrawal: `Rs. 50,000.00`
  - Overdraft: Not permitted
- **Current Account (`CurrentAccount`)**
  - Configurable minimum balance (default `Rs. 0.00`)
  - Configurable overdraft limit (default `Rs. 10,000.00`)

### Admin Dashboard
1. View All Customer Accounts
2. Search Account by Account Number
3. Search Customers by Name
4. View Total Bank Deposits
5. View Total Number of Customers
6. View All Transactions
7. Block or Unblock Customer Account (unblocking resets failed login attempts)
8. Logout

---

## 4. Technology Stack

- **Language:** Java (OpenJDK 17+)
- **Architecture:** Layered Core Java (`model`, `exception`, `util`, `service`, `menu`)
- **Data Structures:** `HashMap` (O(1) customer, account, and email lookups) and `ArrayList` (chronological transaction logs)
- **Security:** `javax.crypto.SecretKeyFactory` (`PBKDF2WithHmacSHA256`), `java.security.SecureRandom`, constant-time digest comparison
- **Persistence:** Local file storage (`data/swynex_bank_data.dat`) via Java Serialization with `.tmp` atomic replacement and `.bak` recovery
- **IDE Support:** VS Code, IntelliJ IDEA, Eclipse (no external libraries or Maven installation required)

---

## 5. Java Concepts Used

| Concept | Implementation in Project |
|---|---|
| **Classes & Objects** | `Customer`, `BankAccount`, `SavingsAccount`, `CurrentAccount`, `Transaction` |
| **Constructors** | Chained and overloaded constructors for account policies (`CurrentAccount`) and snapshot restoration |
| **Encapsulation** | Private fields with validated mutators and unmodifiable transaction list views (`Collections.unmodifiableList`) |
| **Inheritance** | `SavingsAccount` and `CurrentAccount` extend abstract `BankAccount` |
| **Polymorphism** | Overridden `withdraw()`, `getAccountType()`, `getMinimumBalance()`, `getOverdraftLimit()`, and `getAccountRulesSummary()` |
| **Abstraction** | Abstract `BankAccount` base class defining the common contract for all account types |
| **Collections Framework** | `HashMap` for accounts/customers/email index and `ArrayList` for account & global transactions |
| **Exception Handling** | Custom checked exceptions (`InsufficientBalanceException`, `AccountNotFoundException`, `InvalidAmountException`, `AuthenticationException`, `AccountBlockedException`, `DuplicateAccountException`, `ValidationException`) and `try-catch-finally` resource/rollback blocks |
| **File Handling** | `FileStorage` persisting `BankDataSnapshot` atomically with backup and corruption quarantine |

---

## 6. Project Folder Structure

```text
SWYNEX-Banking-Management-System/
├── .gitignore
├── README.md
├── src/
│   ├── main/
│   │   └── java/
│   │       └── com/
│   │           └── swynex/
│   │               └── banking/
│   │                   ├── Main.java
│   │                   ├── exception/
│   │                   │   ├── AccountBlockedException.java
│   │                   │   ├── AccountNotFoundException.java
│   │                   │   ├── AuthenticationException.java
│   │                   │   ├── DuplicateAccountException.java
│   │                   │   ├── InsufficientBalanceException.java
│   │                   │   ├── InvalidAmountException.java
│   │                   │   └── ValidationException.java
│   │                   ├── menu/
│   │                   │   ├── AdminMenu.java
│   │                   │   ├── CustomerMenu.java
│   │                   │   └── MainMenu.java
│   │                   ├── model/
│   │                   │   ├── AccountStatus.java
│   │                   │   ├── AccountType.java
│   │                   │   ├── BankAccount.java
│   │                   │   ├── CurrentAccount.java
│   │                   │   ├── Customer.java
│   │                   │   ├── SavingsAccount.java
│   │                   │   ├── Transaction.java
│   │                   │   ├── TransactionStatus.java
│   │                   │   └── TransactionType.java
│   │                   ├── service/
│   │                   │   ├── AccountService.java
│   │                   │   ├── AuthenticationService.java
│   │                   │   └── BankingService.java
│   │                   └── util/
│   │                       ├── AccountNumberGenerator.java
│   │                       ├── BankDataSnapshot.java
│   │                       ├── ConsoleInput.java
│   │                       ├── ConsolePrinter.java
│   │                       ├── FileStorage.java
│   │                       ├── InputValidator.java
│   │                       └── PasswordHasher.java
│   └── test/
│       └── java/
│           └── com/
│               └── swynex/
│                   └── banking/
│                       └── BankingSystemTest.java
└── data/                       (auto-created at runtime; gitignored)
```

---

## 7. Installation Requirements

- **Java Development Kit (JDK) 17 or higher** (`java -version` and `javac -version` available in PATH).
- Any terminal or IDE (VS Code with *Extension Pack for Java*, IntelliJ IDEA, or Eclipse).
- No internet connection or database server required.

---

## 8. How to Compile and Run

### Option A: Windows PowerShell

```powershell
cd SWYNEX-Banking-Management-System
New-Item -ItemType Directory -Force -Path out | Out-Null
$sources = Get-ChildItem -Path src/main/java -Recurse -Filter *.java | ForEach-Object { $_.FullName }
javac -d out $sources
java -cp out com.swynex.banking.Main
```

### Option B: macOS / Linux / Git Bash

```bash
cd SWYNEX-Banking-Management-System
mkdir -p out
javac -d out $(find src/main/java -name "*.java")
java -cp out com.swynex.banking.Main
```

### Option C: Run in VS Code

1. Open the `SWYNEX-Banking-Management-System` folder in **VS Code**.
2. Install the **Extension Pack for Java** (by Microsoft) if not already installed.
3. Open `src/main/java/com/swynex/banking/Main.java`.
4. Click **Run** above `public static void main(String[] args)` (or press `F5`), and interact in the integrated **Terminal** pane.

### Running the Automated Test Suite

**Windows PowerShell:**
```powershell
cd SWYNEX-Banking-Management-System
New-Item -ItemType Directory -Force -Path out | Out-Null
$mainSources = Get-ChildItem -Path src/main/java -Recurse -Filter *.java | ForEach-Object { $_.FullName }
javac -d out $mainSources
javac -cp out -d out src/test/java/com/swynex/banking/BankingSystemTest.java
java -cp out com.swynex.banking.BankingSystemTest
```

**macOS / Linux / Git Bash:**
```bash
cd SWYNEX-Banking-Management-System
mkdir -p out
javac -d out $(find src/main/java -name "*.java")
javac -cp out -d out src/test/java/com/swynex/banking/BankingSystemTest.java
java -cp out com.swynex.banking.BankingSystemTest
```

---

## 9. Sample Application Output

```text
================================================================================
  SWYNEX BANKING MANAGEMENT SYSTEM
================================================================================
1. Create New Account
2. Customer Login
3. Admin Login
4. About the Application
5. Exit

Enter your choice: 1

--------------------------------------------------------------------------------
  CREATE NEW BANK ACCOUNT
--------------------------------------------------------------------------------
[SUCCESS] Bank account created successfully!
========================================
Customer ID    : CUST1001
Account Number : 10000001
Account Type   : Savings Account
Initial Balance: Rs. 10,000.00
Account Status : ACTIVE
========================================
[INFO] Please save your Account Number (10000001) for login.
```

```text
--------------------------------------------------------------------------------
  DEPOSIT MONEY
--------------------------------------------------------------------------------
Enter deposit amount (Rs.): 5000
[SUCCESS] Deposit completed successfully.

Transaction ID : TXN10003
Transaction    : DEPOSIT
Amount         : Rs. 5,000.00
Account Number : 10000001
Reference      : 10000001
Date & Time    : 2026-12-02 10:09:00
Status         : SUCCESS
Available Bal. : Rs. 15,000.00
========================================
```

```text
--------------------------------------------------------------------------------
  ALL BANK TRANSACTIONS
--------------------------------------------------------------------------------
================================================================================
TXN ID     ACCOUNT    TYPE               AMOUNT         DATE & TIME         STATUS     REFERENCE   
--------------------------------------------------------------------------------
TXN10001   10000001   DEPOSIT            Rs. 10,000.00  2026-12-02 10:08:59 SUCCESS    10000001    
           Description: Initial account opening deposit | Balance After: Rs. 10,000.00
TXN10003   10000001   DEPOSIT            Rs. 5,000.00   2026-12-02 10:09:00 SUCCESS    10000001    
           Description: Cash deposit | Balance After: Rs. 15,000.00
TXN10004   10000001   WITHDRAWAL         Rs. 2,000.00   2026-12-02 10:09:00 SUCCESS    10000001    
           Description: Cash withdrawal | Balance After: Rs. 13,000.00
TXN10005   10000001   TRANSFER_SENT      Rs. 3,000.00   2026-12-02 10:09:00 SUCCESS    10000002    
           Description: Transfer to Priya Nair | Balance After: Rs. 10,000.00
================================================================================
```

---

## 10. Sample Login Information (Local Testing)

### Administrator Login
- **Default Demo Username:** `admin`
- **Default Demo Password:** `Swynex@123`
- **Custom Override (Recommended outside local demo):** Set environment variables `SWYNEX_ADMIN_USER` and `SWYNEX_ADMIN_PASSWORD` before launching the JVM. The application hashes the admin secret in memory using PBKDF2 and never logs passwords.

### Customer Login
1. Select **1. Create New Account** from the Main Menu.
2. Note the generated 8-digit account number (e.g., `10000001`) and use the password you set during registration (must be at least 6 characters containing at least one letter and one number).

---

## 11. Future Enhancements

- Interest calculation scheduler for Savings Accounts.
- Exportable CSV / PDF account statements.
- Optional JDBC / SQLite or PostgreSQL storage adapter implementing a shared repository interface.
- Multi-currency support and scheduled standing instructions.

---

## 12. Internship Information

- **Organization:** SWYNEX Technologies
- **Role:** Java Developer Intern
- **Task:** Task 1 – Java Fundamentals Application (`SWYNEX-Banking-Management-System`)
