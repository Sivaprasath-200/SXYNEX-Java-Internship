# SWYNEX Java Database Application

A Java 17 console application connected to **PostgreSQL** via **JDBC**, implementing full **CRUD (Create, Read, Update, Delete)** operations for a relational **Customer & Order Management System** with strict input validation, SQL injection protection (`PreparedStatement`), externalized credentials, and clean error handling.

---

## Features

- **Relational PostgreSQL Schema (`sql/schema.sql`)**:
  - `customers` table (`id`, `full_name`, `email`, `phone`, `created_at`, `updated_at`)
  - `orders` table (`id`, `customer_id`, `product_name`, `quantity`, `unit_price`, `total_amount`, `status`, `notes`, `created_at`, `updated_at`)
  - Foreign key constraint (`orders.customer_id -> customers.id` with `ON DELETE RESTRICT`), `CHECK` constraints, `UNIQUE` email constraint, indexes, and automatic `updated_at` triggers.
- **Full CRUD via JDBC `PreparedStatement`**:
  - **Customers**: Create, Read (by ID, list all, keyword search), Update, Delete.
  - **Orders**: Create, Read (by ID, list all, filter by status, filter by customer), Update (status-only or full details), Delete.
  - Zero SQL string concatenation with user input; `try-with-resources` ensures every `Connection`, `PreparedStatement`, and `ResultSet` is closed safely.
- **Input Validation Before Database Queries**:
  - Non-empty string checks and max-length enforcement
  - Email and phone format validation
  - Positive integer validation for IDs and quantities
  - Positive decimal validation and rounding for unit prices and computed totals
  - Allowed order statuses (`PENDING`, `CONFIRMED`, `SHIPPED`, `DELIVERED`, `CANCELLED`)
- **Externalized Credentials & Error Handling**:
  - Loads credentials in precedence order: Environment variables (`DB_URL`, `DB_USER`, `DB_PASSWORD`) > `.env` > `config/db.properties`
  - Rejects missing or placeholder credentials with actionable startup guidance
  - Translates PostgreSQL `SQLState` codes (`08001`, `28P01`, `3D000`, `42P01`, `23505`, `23503`, `23514`, `22001`) into clear user-friendly messages

---

## Project Structure

```text
├── config/
│   └── db.properties.example        # Properties config template
├── lib/
│   └── postgresql-42.7.5.jar        # PostgreSQL JDBC driver
├── scripts/
│   ├── run.ps1 / run.sh             # Compile and launch application
│   └── test.ps1 / test.sh           # Compile and run automated tests
├── sql/
│   ├── schema.sql                   # PostgreSQL database schema & triggers
│   └── seed.sql                     # Optional sample data
├── src/
│   ├── main/java/com/swynex/dbapp/
│   │   ├── Main.java
│   │   ├── config/
│   │   │   ├── DatabaseConfig.java
│   │   │   └── DatabaseConnectionManager.java
│   │   ├── dao/
│   │   │   ├── CustomerDao.java
│   │   │   └── OrderDao.java
│   │   ├── exception/
│   │   │   ├── DatabaseException.java
│   │   │   └── ValidationException.java
│   │   ├── model/
│   │   │   ├── Customer.java
│   │   │   ├── Order.java
│   │   │   └── OrderStatus.java
│   │   ├── service/
│   │   │   └── OrderManagementService.java
│   │   ├── ui/
│   │   │   └── ConsoleMenu.java
│   │   └── util/
│   │       └── InputValidator.java
│   └── test/java/com/swynex/dbapp/
│       └── ApplicationTestRunner.java
├── .env.example                     # Environment variable template
├── .gitignore
└── pom.xml                          # Maven build configuration
```

---

## Prerequisites

- **Java 17+** (`java` and `javac`)
- **PostgreSQL 14+** (tested with PostgreSQL 15)
- *(Optional)* **Maven 3.8+** (the project also includes `lib/postgresql-42.7.5.jar` and scripts in `scripts/` so Maven is not required)

---

## Setup & Usage

### 1. Create the Database and Schema

Create the PostgreSQL database and apply `sql/schema.sql` (and optionally `sql/seed.sql`):

```bash
psql -U postgres -c "CREATE DATABASE swynex_orders;"
psql -U postgres -d swynex_orders -f sql/schema.sql
psql -U postgres -d swynex_orders -f sql/seed.sql
```

### 2. Configure Database Credentials

Choose **one** of the following methods (credentials are excluded from Git via `.gitignore`):

- **Option A — `.env` file**
  ```bash
  cp .env.example .env
  # Edit .env and set DB_URL, DB_USER, DB_PASSWORD
  ```
- **Option B — Properties file**
  ```bash
  cp config/db.properties.example config/db.properties
  # Edit config/db.properties and set db.url, db.username, db.password
  ```
- **Option C — Environment variables**
  ```powershell
  $env:DB_URL="jdbc:postgresql://localhost:5432/swynex_orders"
  $env:DB_USER="postgres"
  $env:DB_PASSWORD="your_actual_password"
  ```

### 3. Verify Connection & Run the Application

**Using PowerShell (Windows):**
```powershell
# Verify connection and schema
.\scripts\run.ps1 --check

# Launch interactive CLI menu
.\scripts\run.ps1
```

**Using Bash (Linux/macOS):**
```bash
./scripts/run.sh --check
./scripts/run.sh
```

**Using Maven:**
```bash
mvn compile exec:java -Dexec.mainClass="com.swynex.dbapp.Main"
```

---

## Running Tests

Run the offline unit test suite (validation, status parsing, config precedence, error translation):

```powershell
.\scripts\test.ps1
```

Run both unit tests and the live PostgreSQL CRUD integration test (requires configured DB credentials & initialized schema):

```powershell
.\scripts\test.ps1 --integration
```

---
