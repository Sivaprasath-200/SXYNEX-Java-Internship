# SWYNEX – Student Management System Using Java

A console-based, menu-driven Student Management System built with **Core Java (Java 17+)** for **SWYNEX Technologies Java Developer Internship – Task 1**.

---

## Project Description

The **SWYNEX Student Management System** is an interactive command-line application designed to manage student records in memory during program execution. It provides full CRUD (Create, Read, Update, Delete) operations, alphabetical sorting by student name, and academic statistics reporting while enforcing strict input validation and resilient exception handling.

---

## Project Objectives

- Build a clean, modular, beginner-friendly Core Java console application without external frameworks or databases.
- Demonstrate core Object-Oriented Programming (OOP) principles: encapsulation, constructors, getters/setters, and method overriding.
- Manage dynamic collections of objects using Java's `ArrayList`, `Comparator`, and `TreeMap`.
- Prevent application crashes from invalid or unexpected user input using structured `try-catch` exception handling.
- Follow clean code practices suitable for collaborative GitHub development and IDE workflows (VS Code, IntelliJ IDEA, Eclipse).

---

## Features

1. **Add New Student** – Captures ID, Name, Age, Department, Email, and CGPA with real-time validation and duplicate ID prevention.
2. **View All Students** – Displays all student records in a neatly aligned, dynamically sized console table (or a clear message when empty).
3. **Search Student by ID** – Looks up a student using a reusable loop-based search method and displays full details.
4. **Update Student Details** – Updates Name, Age, Department, Email, and CGPA for an existing student while keeping the original ID unchanged (supports pressing Enter to retain existing field values).
5. **Delete Student** – Locates a student by ID, displays their details, and asks for confirmation (`Y/N`) before removal.
6. **Sort Students by Name** – Sorts all student records alphabetically (case-insensitive) using `Comparator` and displays the sorted table.
7. **Display Student Statistics** – Calculates total students, average CGPA, highest CGPA, lowest CGPA, and department-wise student counts.
8. **Exit Application** – Closes resources and terminates gracefully.

---

## Technology Stack

- **Programming Language:** Java (Core Java only)
- **Java Version:** Java 17 or later (tested on OpenJDK 17)
- **Data Structures:** `ArrayList<Student>`, `TreeMap<String, Integer>`
- **Input Handling:** `java.util.Scanner` (line-based reading with strict parsing)
- **Exception Handling:** `try-catch`, `InputMismatchException`, `IllegalArgumentException`, `NoSuchElementException`
- **IDE Compatibility:** VS Code, IntelliJ IDEA, Eclipse
- **Version Control:** Git & GitHub

---

## Java Concepts Demonstrated

| Concept | Implementation in This Project |
| :--- | :--- |
| **Classes & Objects** | `Student`, `StudentManager`, and `Main` separate data modeling, business logic, and UI control. |
| **Encapsulation** | Private fields in `Student` accessed and mutated safely through validated getters and setters; `id` is `final`. |
| **Constructors & Overloading/Overriding** | Parameterized `Student(...)` constructor validates all attributes; `toString()` is overridden for readable representation. |
| **Collections Framework** | `ArrayList<Student>` stores records; `Comparator` sorts by name; `TreeMap` aggregates department counts. |
| **Exception Handling** | `try-catch` blocks catch `InputMismatchException`, `IllegalArgumentException`, and `NoSuchElementException` so invalid input never crashes the app. |
| **Clean Code & Modularity** | Constants for bounds/menu options, single-responsibility methods, reusable `findStudentById()`, and shared validation helpers. |

---

## Project Folder Structure

```text
SWYNEX-Java-Fundamentals-Application/
├── src/
│   ├── Main.java
│   ├── Student.java
│   └── StudentManager.java
├── .gitignore
└── README.md
```

---

## Installation Requirements

- **Java Development Kit (JDK) 17 or later** installed and added to `PATH`
  - Verify installation:
    ```bash
    java -version
    javac -version
    ```
- **Git** installed (for cloning and pushing to GitHub)
- Optional IDE: **VS Code** (with Extension Pack for Java), **IntelliJ IDEA**, or **Eclipse**

---

## Cloning the Repository

```bash
git clone YOUR_GITHUB_REPOSITORY_URL
cd SWYNEX-Java-Fundamentals-Application
```

---

## Compilation and Execution

From the `SWYNEX-Java-Fundamentals-Application` root directory:

### Compile
```bash
javac -d out src/*.java
```

### Run
```bash
java -cp out Main
```

---

## Sample Console Output

```text
==================================================
          SWYNEX STUDENT MANAGEMENT SYSTEM
==================================================

1. Add New Student
2. View All Students
3. Search Student
4. Update Student Details
5. Delete Student
6. Sort Students by Name
7. Display Student Statistics
8. Exit

==================================================
Enter your choice: 2

====================================================================
                         STUDENT RECORDS
====================================================================
ID       NAME       AGE    DEPARTMENT   EMAIL                 CGPA  
--------------------------------------------------------------------
101      Kishore    20     ECE          kishore@example.com   7.50  
102      Arun       21     CSE          arun@example.com      8.20  
103      Priya      20     IT           priya@example.com     9.10  
104      Bala       22     CSE          bala@example.com      8.80  
====================================================================
Total Students: 4
```

---

## Application Limitations

- **In-Memory Storage Only:** Student records are stored in an `ArrayList<Student>` during execution. Data is **not persisted** to files or a database and is cleared when the application exits.
- **Single-User Console Interface:** Runs locally in a single terminal session without multi-user concurrency.

---

## Future Enhancements

- Persist student records using file handling (CSV / JSON) or JDBC with SQLite/MySQL.
- Add search by student name or department.
- Add sorting options by CGPA, ID, or department.
- Export formatted reports to `.txt` or `.csv` files.
- Add unit tests with JUnit 5.

---
