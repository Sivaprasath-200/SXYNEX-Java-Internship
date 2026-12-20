package com.swynex.library;

import com.swynex.library.config.DatabaseConfig;
import com.swynex.library.config.SqlExceptionTranslator;
import com.swynex.library.dao.BookDao;
import com.swynex.library.dao.BorrowRecordDao;
import com.swynex.library.dao.MemberDao;
import com.swynex.library.exception.BusinessRuleException;
import com.swynex.library.exception.DatabaseException;
import com.swynex.library.exception.ValidationException;
import com.swynex.library.model.BookItem;
import com.swynex.library.model.BookItemType;
import com.swynex.library.model.BorrowRecord;
import com.swynex.library.model.FacultyMember;
import com.swynex.library.model.LibraryMember;
import com.swynex.library.model.LoanStatus;
import com.swynex.library.model.MemberType;
import com.swynex.library.model.PhysicalBook;
import com.swynex.library.model.ReferenceBook;
import com.swynex.library.model.StudentMember;
import com.swynex.library.service.LibraryService;
import com.swynex.library.validator.InputValidator;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Standalone unit and JDBC integration test runner for SWYNEX-Final-Java-Project.
 */
public final class ApplicationTestRunner {

    private int passed = 0;
    private int failed = 0;
    private int skipped = 0;

    public static void main(String[] args) {
        ApplicationTestRunner runner = new ApplicationTestRunner();
        runner.runAll();
    }

    public void runAll() {
        System.out.println("=================================================================");
        System.out.println("  SWYNEX Library System - Automated Test Suite");
        System.out.println("=================================================================");

        runUnitTests();
        runIntegrationTestsIfConfigured();

        System.out.println("-----------------------------------------------------------------");
        System.out.printf("SUMMARY: Passed=%d | Failed=%d | Skipped=%d%n", passed, failed, skipped);
        System.out.println("=================================================================");

        if (failed > 0) {
            System.exit(1);
        }
    }

    private void runUnitTests() {
        System.out.println("\n[UNIT TESTS]");
        test("Polymorphic member borrowing policies (Student vs Faculty)", this::verifyPolymorphicMemberPolicies);
        test("Polymorphic overdue fine calculation", this::verifyPolymorphicFineCalculation);
        test("BookItem polymorphism and stock invariants", this::verifyBookItemPolymorphismAndStock);
        test("BorrowRecord encapsulation and LoanStatus transitions", this::verifyLoanStatusTransitions);
        test("InputValidator ISBN-10, ISBN-13, email, phone, and enums", this::verifyInputValidators);
        test("SqlExceptionTranslator maps PostgreSQL SQLState codes", this::verifySqlStateTranslation);
        test("Pre-DB validation short-circuits before connecting", this::verifyPreDbValidationShortCircuit);
    }

    private void runIntegrationTestsIfConfigured() {
        System.out.println("\n[JDBC INTEGRATION TESTS]");
        DatabaseConfig dbConfig;
        try {
            dbConfig = DatabaseConfig.load();
            try (Connection conn = dbConfig.getConnection()) {
                if (!conn.isValid(3)) {
                    skip("Database integration suite", "Connection validation failed");
                    return;
                }
            }
        } catch (DatabaseException | SQLException ex) {
            skip("Database integration suite", "PostgreSQL not configured/reachable (" + ex.getMessage() + ")");
            return;
        }

        LibraryService service = new LibraryService(dbConfig);
        MemberDao memberDao = new MemberDao(dbConfig);
        BookDao bookDao = new BookDao(dbConfig);
        BorrowRecordDao borrowDao = new BorrowRecordDao(dbConfig);

        String suffix = UUID.randomUUID().toString().substring(0, 8);
        Long studentId = null;
        Long physicalBookId = null;
        Long referenceBookId = null;
        Long borrowRecordId = null;

        try {
            final Long[] holders = new Long[4];

            test("JDBC CRUD: register member and add physical/reference books", () -> {
                LibraryMember student = service.registerMember(
                        "Test Student " + suffix,
                        "student." + suffix + "@campus.edu",
                        "9876543210",
                        "STUDENT");
                assertNotNull(student.getId(), "Saved student ID");
                holders[0] = student.getId();

                BookItem physical = service.addBook(
                        generateUniqueIsbn13(),
                        "Integration Java " + suffix,
                        "Author One",
                        "CS",
                        "PHYSICAL",
                        2,
                        "TST-01");
                assertNotNull(physical.getId(), "Saved physical book ID");
                holders[1] = physical.getId();

                BookItem ref = service.addBook(
                        generateUniqueIsbn13(),
                        "Integration Ref " + suffix,
                        "Author Two",
                        "Reference",
                        "REFERENCE",
                        1,
                        "REF-01");
                assertNotNull(ref.getId(), "Saved reference book ID");
                holders[2] = ref.getId();
            });

            studentId = holders[0];
            physicalBookId = holders[1];
            referenceBookId = holders[2];

            if (studentId == null || physicalBookId == null || referenceBookId == null) {
                skip("Remaining JDBC transaction tests", "Setup failed");
                return;
            }

            final Long sId = studentId;
            final Long pId = physicalBookId;
            final Long rId = referenceBookId;

            test("JDBC ACID Transaction: issue book decrements stock & creates loan", () -> {
                LocalDate issueDate = LocalDate.now().minusDays(20);
                BorrowRecord record = service.issueBook(sId, pId, issueDate);
                assertNotNull(record.getId(), "Borrow record ID");
                assertEquals(LoanStatus.ACTIVE, record.getStatus(), "Initial loan status");
                assertEquals(issueDate.plusDays(14), record.getDueDate(), "Student 14-day due date");
                holders[3] = record.getId();

                BookItem reloaded = bookDao.findById(pId).orElseThrow();
                assertEquals(1, reloaded.getAvailableCopies(), "Available copies decremented from 2 to 1");
            });

            borrowRecordId = holders[3];

            test("JDBC Transaction Rollback: borrowing REFERENCE book fails atomically", () -> {
                int beforeCopies = bookDao.findById(rId).orElseThrow().getAvailableCopies();
                assertThrows(BusinessRuleException.class, () -> service.issueBook(sId, rId));
                int afterCopies = bookDao.findById(rId).orElseThrow().getAvailableCopies();
                assertEquals(beforeCopies, afterCopies, "Reference book copies remain unchanged");
            });

            final Long brId = borrowRecordId;
            if (brId != null) {
                test("JDBC ACID Transaction: return overdue book calculates ₹5/day fine & restores stock", () -> {
                    LocalDate returnDate = LocalDate.now();
                    BorrowRecord returned = service.returnBook(brId, returnDate);
                    assertEquals(LoanStatus.RETURNED, returned.getStatus(), "Returned status");
                    // Issued 20 days ago, 14-day period -> 6 days overdue -> 6 * 5.00 = 30.00
                    assertEquals(new BigDecimal("30.00"), returned.getFineAmount(), "Student overdue fine");

                    BookItem reloaded = bookDao.findById(pId).orElseThrow();
                    assertEquals(2, reloaded.getAvailableCopies(), "Available copies restored to 2");

                    List<BorrowRecord> history = service.getMemberBorrowingHistory(sId);
                    assertTrue(history.stream().anyMatch(r -> brId.equals(r.getId())), "Loan appears in member history");
                });
            }
        } finally {
            cleanupIntegrationFixtures(borrowDao, bookDao, memberDao, borrowRecordId, physicalBookId, referenceBookId, studentId);
        }
    }

    private void cleanupIntegrationFixtures(
            BorrowRecordDao borrowDao,
            BookDao bookDao,
            MemberDao memberDao,
            Long borrowRecordId,
            Long physicalBookId,
            Long referenceBookId,
            Long studentId) {
        try {
            if (borrowRecordId != null) {
                borrowDao.deleteById(borrowRecordId);
            }
            if (physicalBookId != null) {
                bookDao.deleteById(physicalBookId);
            }
            if (referenceBookId != null) {
                bookDao.deleteById(referenceBookId);
            }
            if (studentId != null) {
                memberDao.deleteById(studentId);
            }
        } catch (DatabaseException ignored) {
            // Best-effort cleanup
        }
    }

    private String generateUniqueIsbn13() {
        long baseNum = 978_000000000L + (Math.abs(UUID.randomUUID().getMostSignificantBits()) % 899_999_999L);
        String first12 = String.format("%012d", baseNum);
        int sum = 0;
        for (int i = 0; i < 12; i++) {
            int digit = first12.charAt(i) - '0';
            sum += (i % 2 == 0) ? digit : digit * 3;
        }
        int checkDigit = (10 - (sum % 10)) % 10;
        return first12 + checkDigit;
    }

    // -------------------------------------------------------------------------
    // Unit Test Implementations
    // -------------------------------------------------------------------------

    private void verifyPolymorphicMemberPolicies() {
        LibraryMember student = new StudentMember("Aarav", "aarav@campus.edu", "9876543210");
        LibraryMember faculty = new FacultyMember("Dr. Rao", "rao@campus.edu", "9876543211");

        assertEquals(MemberType.STUDENT, student.getMemberType(), "Student type");
        assertEquals(3, student.getMaxBooksAllowed(), "Student max books");
        assertEquals(14, student.getLoanPeriodDays(), "Student loan period");
        assertEquals(new BigDecimal("5.00"), student.getDailyFineRate(), "Student daily fine");

        assertEquals(MemberType.FACULTY, faculty.getMemberType(), "Faculty type");
        assertEquals(8, faculty.getMaxBooksAllowed(), "Faculty max books");
        assertEquals(30, faculty.getLoanPeriodDays(), "Faculty loan period");
        assertEquals(new BigDecimal("2.00"), faculty.getDailyFineRate(), "Faculty daily fine");
    }

    private void verifyPolymorphicFineCalculation() {
        LibraryMember student = new StudentMember("Aarav", "aarav@campus.edu", "9876543210");
        LibraryMember faculty = new FacultyMember("Dr. Rao", "rao@campus.edu", "9876543211");

        LocalDate dueDate = LocalDate.of(2026, 5, 10);
        assertEquals(new BigDecimal("0.00"), student.calculateOverdueFine(dueDate, dueDate), "On-time fine");
        assertEquals(new BigDecimal("0.00"), student.calculateOverdueFine(dueDate, dueDate.minusDays(2)), "Early fine");
        assertEquals(new BigDecimal("20.00"), student.calculateOverdueFine(dueDate, dueDate.plusDays(4)), "Student 4d fine");
        assertEquals(new BigDecimal("8.00"), faculty.calculateOverdueFine(dueDate, dueDate.plusDays(4)), "Faculty 4d fine");
    }

    private void verifyBookItemPolymorphismAndStock() throws BusinessRuleException {
        BookItem physical = new PhysicalBook("9780134685991", "Effective Java", "Joshua Bloch", "CS", 1, 1, "A1");
        BookItem reference = new ReferenceBook("9780199573790", "Oxford Dict", "OUP", "Ref", 2, 2, "R1");

        assertEquals(BookItemType.PHYSICAL, physical.getItemType(), "Physical type");
        assertTrue(physical.isBorrowable(), "Physical book is borrowable");
        physical.borrowOneCopy();
        assertEquals(0, physical.getAvailableCopies(), "Copies decremented to 0");
        assertThrows(BusinessRuleException.class, physical::borrowOneCopy);
        physical.returnOneCopy();
        assertEquals(1, physical.getAvailableCopies(), "Copies restored to 1");

        assertEquals(BookItemType.REFERENCE, reference.getItemType(), "Reference type");
        assertTrue(!reference.isBorrowable(), "Reference book is non-borrowable");
        assertThrows(BusinessRuleException.class, reference::borrowOneCopy);
        assertThrows(IllegalArgumentException.class,
                () -> new PhysicalBook("9780134685991", "Bad", "Auth", "CS", 2, 3, "A1"));
    }

    private void verifyLoanStatusTransitions() throws BusinessRuleException {
        LocalDate issue = LocalDate.of(2026, 6, 1);
        LocalDate due = LocalDate.of(2026, 6, 15);
        BorrowRecord record = new BorrowRecord(1L, 1L, issue, due);
        assertEquals(LoanStatus.ACTIVE, record.getStatus(), "Initial status ACTIVE");

        record.markOverdue();
        assertEquals(LoanStatus.OVERDUE, record.getStatus(), "Transition ACTIVE -> OVERDUE");

        record.markReturned(LocalDate.of(2026, 6, 18), new BigDecimal("15.00"));
        assertEquals(LoanStatus.RETURNED, record.getStatus(), "Transition OVERDUE -> RETURNED");
        assertEquals(new BigDecimal("15.00"), record.getFineAmount(), "Recorded fine");

        assertThrows(BusinessRuleException.class, record::markOverdue);
        assertThrows(BusinessRuleException.class, () -> record.markReturned(LocalDate.of(2026, 6, 19), BigDecimal.ZERO));
    }

    private void verifyInputValidators() throws ValidationException {
        assertEquals("0201633612", InputValidator.normalizeAndValidateIsbn("0-201-63361-2"), "ISBN-10 normalized");
        assertEquals("080442957X", InputValidator.normalizeAndValidateIsbn("0-8044-2957-x"), "ISBN-10 X check digit");
        assertEquals("9780134685991", InputValidator.normalizeAndValidateIsbn("978-0-13-468599-1"), "ISBN-13 normalized");
        assertThrows(ValidationException.class, () -> InputValidator.normalizeAndValidateIsbn("9780134685999"));

        assertEquals("user@campus.edu", InputValidator.validateEmail("  USER@Campus.edu "), "Email normalized");
        assertThrows(ValidationException.class, () -> InputValidator.validateEmail("bad-email"));

        assertEquals("9876543210", InputValidator.normalizeAndValidatePhone("987-654-3210"), "10-digit phone");
        assertThrows(ValidationException.class, () -> InputValidator.normalizeAndValidatePhone("12345"));

        assertEquals(MemberType.FACULTY, InputValidator.parseEnum(MemberType.class, "faculty", "Member type"), "Enum");
        assertThrows(ValidationException.class, () -> InputValidator.parseEnum(MemberType.class, "GUEST", "Member type"));
        assertThrows(ValidationException.class, () -> InputValidator.validateCopyCounts(2, 5));
    }

    private void verifySqlStateTranslation() {
        String dup = SqlExceptionTranslator.translateState("Save member", "23505", "duplicate key");
        assertTrue(dup.startsWith("[DATABASE ERROR]"), "Starts with [DATABASE ERROR]");
        assertTrue(dup.contains("unique constraint"), "Unique constraint explanation");

        String connErr = SqlExceptionTranslator.translateState("Connect", "08001", "connection refused");
        assertTrue(connErr.contains("Unable to connect to PostgreSQL"), "Connection explanation");

        String missingTable = SqlExceptionTranslator.translateState("Query", "42P01", "relation missing");
        assertTrue(missingTable.contains("sql/schema.sql"), "Missing table guidance");
    }

    private void verifyPreDbValidationShortCircuit() {
        DatabaseConfig unreachableConfig = new DatabaseConfig("jdbc:postgresql://localhost:1/nonexistent", "u", "p");
        LibraryService service = new LibraryService(unreachableConfig);
        assertThrows(ValidationException.class,
                () -> service.registerMember("Jane Doe", "not-an-email", "9876543210", "STUDENT"));
        assertThrows(ValidationException.class,
                () -> service.addBook("1234567890", "Title", "Author", "CS", "PHYSICAL", 1, "A1"));
        assertThrows(ValidationException.class,
                () -> service.issueBook(-5L, 1L));
    }

    // -------------------------------------------------------------------------
    // Lightweight Assertion Framework
    // -------------------------------------------------------------------------

    @FunctionalInterface
    private interface ThrowingRunnable {
        void run() throws Exception;
    }

    private void test(String name, ThrowingRunnable body) {
        try {
            body.run();
            passed++;
            System.out.println("  [PASS] " + name);
        } catch (Throwable ex) {
            failed++;
            System.out.println("  [FAIL] " + name + " -> " + ex.getClass().getSimpleName() + ": " + ex.getMessage());
        }
    }

    private void skip(String name, String reason) {
        skipped++;
        System.out.println("  [SKIP] " + name + " (" + reason + ")");
    }

    private void assertTrue(boolean condition, String label) {
        if (!condition) {
            throw new AssertionError("Expected true for: " + label);
        }
    }

    private void assertNotNull(Object value, String label) {
        if (value == null) {
            throw new AssertionError("Expected non-null for: " + label);
        }
    }

    private void assertEquals(Object expected, Object actual, String label) {
        if (expected == null && actual == null) {
            return;
        }
        if (expected == null || !expected.equals(actual)) {
            throw new AssertionError(label + " -> expected <" + expected + "> but was <" + actual + ">");
        }
    }

    private void assertThrows(Class<? extends Throwable> expectedType, ThrowingRunnable action) {
        try {
            action.run();
        } catch (Throwable thrown) {
            if (expectedType.isInstance(thrown)) {
                return;
            }
            throw new AssertionError(
                    "Expected " + expectedType.getSimpleName() + " but caught " + thrown.getClass().getSimpleName()
                            + ": " + thrown.getMessage());
        }
        throw new AssertionError("Expected " + expectedType.getSimpleName() + " to be thrown, but nothing was thrown.");
    }
}
