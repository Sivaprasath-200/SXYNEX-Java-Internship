# SWYNEX-Final-Java-Project — Smart Campus & Library Resource Management System

A standalone **Java 17 + PostgreSQL JDBC** application demonstrating object-oriented design, normalized relational database modeling, ACID transactions, pre-query input validation, custom exception handling, and automated testing.

---

## 1. Architecture Overview

```text
+-------------------------------------------------------------------------+
|                           CLI Presentation Layer                         |
|   com.swynex.library.Main  -->  com.swynex.library.ui.ConsoleMenu        |
+-------------------------------------------------------------------------+
                                      |
                                      v
+-------------------------------------------------------------------------+
|                      Validation & Service Layer                          |
|   InputValidator (ISBN-10/13, Email, 10-digit Phone, Enums, Ranges)      |
|   LibraryService (Member, Catalog, ACID Issue/Return & Fine Rules)       |
+-------------------------------------------------------------------------+
          |                                             |
          v                                             v
+-----------------------------------+   +---------------------------------+
|         OOP Domain Model          |   |      JDBC Persistence Layer     |
| Identifiable, Auditable           |   | BaseRepository<T, ID>           |
| LibraryMember                     |   | MemberDao, BookDao              |
|  ├─ StudentMember (3 / 14d / ₹5)  |   | BorrowRecordDao                 |
|  └─ FacultyMember (8 / 30d / ₹2)  |   | DatabaseConfig (.env / ENV)     |
| BookItem                          |   | SqlExceptionTranslator          |
|  ├─ PhysicalBook (borrowable)     |   +---------------------------------+
|  └─ ReferenceBook (in-library)    |                   |
| BorrowRecord + LoanStatus         |                   v
+-----------------------------------+   +---------------------------------+
                                        |        PostgreSQL 15+ DB        |
                                        |  members | books | borrow_records|
                                        +---------------------------------+
```

### Package Layout

| Package | Responsibility |
| :--- | :--- |
| `com.swynex.library` | Entry point (`Main`) and automated test suite (`ApplicationTestRunner`) |
| `com.swynex.library.model` | Interfaces (`Identifiable`, `Auditable`), enums, and polymorphic domain hierarchy |
| `com.swynex.library.dao` | `BaseRepository<T, ID>` and parameterized JDBC DAOs (`MemberDao`, `BookDao`, `BorrowRecordDao`) |
| `com.swynex.library.service` | Business rules, polymorphic fine calculations, and `conn.setAutoCommit(false)` transactions |
| `com.swynex.library.validator` | Pre-DB `InputValidator` checks (ISBN-10/13, email, 10-digit phone, IDs, copy counts, enums) |
| `com.swynex.library.exception` | Custom checked hierarchy (`LibraryException`, `ValidationException`, `BusinessRuleException`, `DatabaseException`) |
| `com.swynex.library.config` | Externalized `.env` / environment credential loading (`DatabaseConfig`) and SQLState translation |
| `com.swynex.library.ui` | Interactive console menu (`ConsoleMenu`) |

---

## 2. Relational ER Schema

Defined in [`sql/schema.sql`](sql/schema.sql) and seeded with sample records in [`sql/seed.sql`](sql/seed.sql):

```text
members (member_id PK, full_name, email UNIQUE, phone, member_type, active, created_at, updated_at)
   │ 1
   │
   │ N (ON DELETE RESTRICT)
borrow_records (record_id PK, member_id FK, book_id FK, issue_date, due_date, return_date, fine_amount, status)
   │ N (ON DELETE RESTRICT)
   │
   │ 1
books (book_id PK, isbn UNIQUE, title, author, category, item_type, total_copies, available_copies, shelf_location)
```

Key constraints enforced at the database layer:
- `members.email` and `books.isbn` are `UNIQUE`.
- `books.available_copies` enforces `CHECK (available_copies >= 0 AND available_copies <= total_copies)`.
- `borrow_records.due_date` enforces `CHECK (due_date >= issue_date)`.
- Foreign keys `member_id` and `book_id` use `ON DELETE RESTRICT` so historical loans cannot be orphaned.

---

## 3. PostgreSQL Setup

1. Create the database in PostgreSQL:
   ```sql
   CREATE DATABASE swynex_library;
   ```
2. Apply the schema and seed data:
   ```powershell
   psql -U postgres -d swynex_library -f sql/schema.sql
   psql -U postgres -d swynex_library -f sql/seed.sql
   ```
3. Configure credentials by copying `.env.example` to `.env` (or setting `DB_URL`, `DB_USER`, and `DB_PASSWORD` in your shell environment):
   ```powershell
   Copy-Item .env.example .env
   ```
   Edit `.env`:
   ```env
   DB_URL=jdbc:postgresql://localhost:5432/swynex_library
   DB_USER=postgres
   DB_PASSWORD=your_postgres_password
   ```

---

## 4. Build, Run & Test Commands

### Option A: PowerShell Runner (`scripts/run.ps1`, uses `lib/postgresql-42.7.5.jar`)

```powershell
# Compile main sources
.\scripts\run.ps1 -Mode compile

# Run automated unit + integration test suite
.\scripts\run.ps1 -Mode test

# Launch interactive CLI application
.\scripts\run.ps1 -Mode run
```

### Option B: Apache Maven (`pom.xml`)

```powershell
mvn clean compile
mvn exec:java
```

---

## 5. Sample Terminal Outputs

### Running the Automated Test Suite (`.\scripts\run.ps1 -Mode test`)

```text
=================================================================
  SWYNEX Library System - Automated Test Suite
=================================================================

[UNIT TESTS]
  [PASS] Polymorphic member borrowing policies (Student vs Faculty)
  [PASS] Polymorphic overdue fine calculation
  [PASS] BookItem polymorphism and stock invariants
  [PASS] BorrowRecord encapsulation and LoanStatus transitions
  [PASS] InputValidator ISBN-10, ISBN-13, email, phone, and enums
  [PASS] SqlExceptionTranslator maps PostgreSQL SQLState codes
  [PASS] Pre-DB validation short-circuits before connecting

[JDBC INTEGRATION TESTS]
  [SKIP] Database integration suite (PostgreSQL not configured/reachable ...)
-----------------------------------------------------------------
SUMMARY: Passed=7 | Failed=0 | Skipped=1
=================================================================
```
*(When `.env` or environment variables point to a running PostgreSQL instance with `sql/schema.sql` applied, the `[JDBC INTEGRATION TESTS]` execute live CRUD, ACID issue/return, fine calculation, and rollback checks.)*

### Interactive CLI Session (`.\scripts\run.ps1 -Mode run`)

```text
=================================================================
  SWYNEX Smart Campus & Library Resource Management System
  Java 17 + PostgreSQL JDBC | OOP + ACID Transactions
=================================================================

--- MAIN MENU ---
1. Member Management
2. Catalog Management
3. Circulation & Reports
0. Exit
Select an option: 3

--- CIRCULATION & REPORTS ---
1. Issue Book
2. Return Book (Auto Overdue Fine)
3. View Active Loans
4. View Overdue Loans Report
5. Check Member Borrowing History
0. Back to Main Menu
Select an option: 1
Member ID: 1
Book ID: 2
Issue Date (YYYY-MM-DD, blank for today):
[SUCCESS] Book issued: Loan #3 | Aarav Sharma (#1) -> Clean Code (#2) | Issued: 2026-12-12 | Due: 2026-12-26 | Returned: - | Fine: ₹0.00 | Status: ACTIVE
```
