# Library Management System (Java OOP Project)

A clean, runnable Java 17 project demonstrating the four pillars of Object-Oriented Programming (**Encapsulation**, **Inheritance**, **Abstraction**, and **Polymorphism**) in a **Library Management System** domain.

## Project Structure

```text
.
├── src/com/library/
│   ├── Main.java                      # OOP Pillars Showcase & Interactive CLI menu
│   ├── model/
│   │   ├── Borrowable.java            # Interface (Abstraction)
│   │   ├── LibraryItem.java           # Abstract base class for catalog items
│   │   ├── Book.java                  # Subclass of LibraryItem
│   │   ├── Magazine.java              # Subclass of LibraryItem
│   │   ├── Audiobook.java             # Subclass of LibraryItem
│   │   ├── Person.java                # Abstract base class for people
│   │   ├── Member.java                # Subclass of Person (borrow limits & tiers)
│   │   └── Librarian.java             # Subclass of Person (staff metadata)
│   └── service/
│       └── LibraryCatalog.java        # Catalog management & overloaded search
└── test/com/library/
    └── LibrarySystemTest.java         # Self-contained verification suite
```

## How the Four Pillars of OOP Are Demonstrated

1. **Encapsulation**
   - All fields in `LibraryItem`, `Book`, `Magazine`, `Audiobook`, `Person`, `Member`, `Librarian`, and `LibraryCatalog` are `private`.
   - Public getters and setters validate inputs (e.g., non-blank titles/names, valid publication years, positive page counts, valid email addresses) and throw `IllegalArgumentException` on invalid state.
   - Collection getters (`Member.getBorrowedItems()`, `LibraryCatalog.getAllItems()`, `LibraryCatalog.getAllPeople()`) return unmodifiable lists (`Collections.unmodifiableList`).

2. **Inheritance**
   - `LibraryItem` is extended by `Book`, `Magazine`, and `Audiobook`, which inherit shared fields (`id`, `title`, `publicationYear`, `available`, `borrowedBy`) and borrow/return behavior while adding type-specific attributes.
   - `Person` is extended by `Member` and `Librarian`.

3. **Abstraction**
   - `Borrowable` defines the high-level contract (`checkout(Member)`, `returnItem()`, `isAvailable()`).
   - `LibraryItem` is an `abstract` class implementing `Borrowable` and declaring abstract methods `calculateLateFee(int daysLate)`, `getItemType()`, and `getSpecificDetails()`.
   - `Person` is an `abstract` class declaring `getRoleDescription()`.

4. **Polymorphism**
   - **Method Overriding (`@Override`)**: `Book`, `Magazine`, and `Audiobook` each override `calculateLateFee(int)`, `getItemType()`, and `getSpecificDetails()`. `LibraryCatalog` stores a `List<LibraryItem>` and dispatches calls dynamically at runtime.
   - **Method Overloading**:
     - `LibraryItem.calculateLateFee(int daysLate)` vs. `LibraryItem.calculateLateFee(int daysLate, Member member)` (50% discount for `PREMIUM` members).
     - `LibraryCatalog.search(int id)`, `LibraryCatalog.search(String titleKeyword)`, and `LibraryCatalog.search(String titleKeyword, Class<T> itemType)`.

## Build and Run

Compile both `src` and `test`:

```powershell
javac -d out src/com/library/model/*.java src/com/library/service/*.java src/com/library/Main.java test/com/library/LibrarySystemTest.java
```

Run the OOP Showcase Demo:

```powershell
java -cp out com.library.Main
```

Run the Interactive Console Menu:

```powershell
java -cp out com.library.Main --interactive
```

Run the Test Suite:

```powershell
java -cp out com.library.LibrarySystemTest
```
