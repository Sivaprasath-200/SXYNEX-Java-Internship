package com.swynex.library.service;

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
import com.swynex.library.validator.InputValidator;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Application service orchestrating input validation, polymorphic business rules,
 * and ACID JDBC transactions across members, catalog items, and circulation records.
 */
public class LibraryService {

    private final DatabaseConfig dbConfig;
    private final MemberDao memberDao;
    private final BookDao bookDao;
    private final BorrowRecordDao borrowRecordDao;

    public LibraryService(DatabaseConfig dbConfig) {
        this(dbConfig, new MemberDao(dbConfig), new BookDao(dbConfig), new BorrowRecordDao(dbConfig));
    }

    public LibraryService(
            DatabaseConfig dbConfig,
            MemberDao memberDao,
            BookDao bookDao,
            BorrowRecordDao borrowRecordDao) {
        this.dbConfig = dbConfig;
        this.memberDao = memberDao;
        this.bookDao = bookDao;
        this.borrowRecordDao = borrowRecordDao;
    }

    // -------------------------------------------------------------------------
    // Member Management
    // -------------------------------------------------------------------------

    public LibraryMember registerMember(
            String fullName,
            String email,
            String phone,
            String memberTypeInput) throws ValidationException, DatabaseException {
        String validName = InputValidator.validateRequiredText(fullName, "Full name", 120);
        String validEmail = InputValidator.validateEmail(email);
        String validPhone = InputValidator.normalizeAndValidatePhone(phone);
        MemberType type = InputValidator.parseEnum(MemberType.class, memberTypeInput, "Member type");

        LibraryMember member = switch (type) {
            case STUDENT -> new StudentMember(validName, validEmail, validPhone);
            case FACULTY -> new FacultyMember(validName, validEmail, validPhone);
        };
        return memberDao.save(member);
    }

    public List<LibraryMember> listAllMembers() throws DatabaseException {
        return memberDao.findAll();
    }

    public List<LibraryMember> searchMembers(String query) throws ValidationException, DatabaseException {
        String trimmed = InputValidator.validateRequiredText(query, "Search query", 160);
        if (trimmed.matches("^\\d+$")) {
            long id = Long.parseLong(trimmed);
            InputValidator.validatePositiveId(id, "Member ID");
            Optional<LibraryMember> byId = memberDao.findById(id);
            return byId.map(List::of).orElseGet(List::of);
        }
        return memberDao.searchByNameOrEmail(trimmed);
    }

    public LibraryMember updateMemberContact(Long memberId, String newEmail, String newPhone)
            throws ValidationException, BusinessRuleException, DatabaseException {
        InputValidator.validatePositiveId(memberId, "Member ID");
        String validEmail = InputValidator.validateEmail(newEmail);
        String validPhone = InputValidator.normalizeAndValidatePhone(newPhone);

        boolean updated = memberDao.updateContactInfo(memberId, validEmail, validPhone);
        if (!updated) {
            throw new BusinessRuleException("Member #" + memberId + " was not found.");
        }
        return memberDao.findById(memberId)
                .orElseThrow(() -> new BusinessRuleException("Member #" + memberId + " was not found."));
    }

    public void deactivateMember(Long memberId)
            throws ValidationException, BusinessRuleException, DatabaseException {
        InputValidator.validatePositiveId(memberId, "Member ID");
        boolean updated = memberDao.deactivate(memberId);
        if (!updated) {
            throw new BusinessRuleException("Member #" + memberId + " was not found.");
        }
    }

    public void deleteMember(Long memberId)
            throws ValidationException, BusinessRuleException, DatabaseException {
        InputValidator.validatePositiveId(memberId, "Member ID");
        boolean deleted = memberDao.deleteById(memberId);
        if (!deleted) {
            throw new BusinessRuleException("Member #" + memberId + " was not found.");
        }
    }

    // -------------------------------------------------------------------------
    // Catalog Management
    // -------------------------------------------------------------------------

    public BookItem addBook(
            String isbn,
            String title,
            String author,
            String category,
            String itemTypeInput,
            int totalCopies,
            String shelfLocation) throws ValidationException, DatabaseException {
        String validIsbn = InputValidator.normalizeAndValidateIsbn(isbn);
        String validTitle = InputValidator.validateRequiredText(title, "Title", 200);
        String validAuthor = InputValidator.validateRequiredText(author, "Author", 150);
        String validCategory = InputValidator.validateRequiredText(category, "Category", 80);
        BookItemType itemType = InputValidator.parseEnum(BookItemType.class, itemTypeInput, "Book item type");
        InputValidator.validatePositiveInt(totalCopies, "Total copies");
        String validShelf = InputValidator.validateRequiredText(shelfLocation, "Shelf location", 60);

        BookItem book = switch (itemType) {
            case PHYSICAL -> new PhysicalBook(
                    validIsbn, validTitle, validAuthor, validCategory, totalCopies, totalCopies, validShelf);
            case REFERENCE -> new ReferenceBook(
                    validIsbn, validTitle, validAuthor, validCategory, totalCopies, totalCopies, validShelf);
        };
        return bookDao.save(book);
    }

    public List<BookItem> listAllBooks() throws DatabaseException {
        return bookDao.findAll();
    }

    public List<BookItem> searchBooks(String keyword) throws ValidationException, DatabaseException {
        String validKeyword = InputValidator.validateRequiredText(keyword, "Search keyword", 200);
        return bookDao.search(validKeyword);
    }

    public BookItem updateBookCopies(Long bookId, int newTotalCopies)
            throws ValidationException, BusinessRuleException, DatabaseException {
        InputValidator.validatePositiveId(bookId, "Book ID");
        InputValidator.validatePositiveInt(newTotalCopies, "Total copies");

        BookItem existing = bookDao.findById(bookId)
                .orElseThrow(() -> new BusinessRuleException("Book #" + bookId + " was not found."));

        int checkedOutCopies = existing.getTotalCopies() - existing.getAvailableCopies();
        if (newTotalCopies < checkedOutCopies) {
            throw new BusinessRuleException(
                    "Cannot reduce total copies to " + newTotalCopies + " because "
                            + checkedOutCopies + " copy/copies are currently borrowed.");
        }
        int newAvailableCopies = newTotalCopies - checkedOutCopies;
        bookDao.updateCopyCounts(bookId, newTotalCopies, newAvailableCopies);
        return bookDao.findById(bookId)
                .orElseThrow(() -> new BusinessRuleException("Book #" + bookId + " was not found."));
    }

    public void removeBook(Long bookId)
            throws ValidationException, BusinessRuleException, DatabaseException {
        InputValidator.validatePositiveId(bookId, "Book ID");
        boolean deleted = bookDao.deleteById(bookId);
        if (!deleted) {
            throw new BusinessRuleException("Book #" + bookId + " was not found.");
        }
    }

    // -------------------------------------------------------------------------
    // Circulation & Reports (ACID JDBC Transactions)
    // -------------------------------------------------------------------------

    public BorrowRecord issueBook(Long memberId, Long bookId)
            throws ValidationException, BusinessRuleException, DatabaseException {
        return issueBook(memberId, bookId, LocalDate.now());
    }

    /**
     * Issues a book inside a single atomic JDBC transaction:
     * validates member eligibility, locks catalog row, checks stock and loan limits,
     * creates borrow record, and decrements available_copies.
     */
    public BorrowRecord issueBook(Long memberId, Long bookId, LocalDate issueDate)
            throws ValidationException, BusinessRuleException, DatabaseException {
        InputValidator.validatePositiveId(memberId, "Member ID");
        InputValidator.validatePositiveId(bookId, "Book ID");
        if (issueDate == null) {
            throw new ValidationException("Issue date cannot be null.");
        }

        Connection conn = dbConfig.getConnection();
        try {
            conn.setAutoCommit(false);

            LibraryMember member = memberDao.findById(conn, memberId)
                    .orElseThrow(() -> new BusinessRuleException("Member #" + memberId + " was not found."));
            if (!member.isActive()) {
                throw new BusinessRuleException(
                        "Member '" + member.getFullName() + "' (#" + memberId + ") is inactive and cannot borrow books.");
            }

            BookItem book = bookDao.findByIdForUpdate(conn, bookId)
                    .orElseThrow(() -> new BusinessRuleException("Book #" + bookId + " was not found."));
            if (!book.isBorrowable()) {
                throw new BusinessRuleException(
                        "Book '" + book.getTitle() + "' is a REFERENCE book and cannot be borrowed.");
            }
            if (book.getAvailableCopies() <= 0) {
                throw new BusinessRuleException(
                        "Book '" + book.getTitle() + "' currently has 0 available copies.");
            }

            int openLoans = borrowRecordDao.countOpenLoansByMember(conn, memberId);
            if (openLoans >= member.getMaxBooksAllowed()) {
                throw new BusinessRuleException(
                        String.format(
                                "Borrowing limit reached: %s (%s) already has %d/%d open loans.",
                                member.getFullName(), member.getMemberType(), openLoans, member.getMaxBooksAllowed()));
            }

            if (borrowRecordDao.hasOpenLoanForBook(conn, memberId, bookId)) {
                throw new BusinessRuleException(
                        "Member '" + member.getFullName() + "' already has an active loan for '"
                                + book.getTitle() + "'.");
            }

            LocalDate dueDate = issueDate.plusDays(member.getLoanPeriodDays());
            BorrowRecord record = new BorrowRecord(memberId, bookId, issueDate, dueDate);

            borrowRecordDao.save(conn, record);
            boolean decremented = bookDao.decrementAvailableCopies(conn, bookId);
            if (!decremented) {
                throw new BusinessRuleException("Failed to reserve copy for Book #" + bookId + ".");
            }

            conn.commit();
            record.attachDisplayMetadata(member.getFullName(), member.getMemberType(), book.getTitle(), book.getIsbn());
            return record;
        } catch (BusinessRuleException | DatabaseException ex) {
            rollbackQuietly(conn);
            throw ex;
        } catch (SQLException ex) {
            rollbackQuietly(conn);
            throw SqlExceptionTranslator.translate("Issue book transaction", ex);
        } catch (RuntimeException ex) {
            rollbackQuietly(conn);
            throw ex;
        } finally {
            closeQuietly(conn);
        }
    }

    public BorrowRecord returnBook(Long recordId)
            throws ValidationException, BusinessRuleException, DatabaseException {
        return returnBook(recordId, LocalDate.now());
    }

    /**
     * Returns a borrowed book inside a single atomic JDBC transaction:
     * locks loan record, computes polymorphic overdue fine, transitions status to RETURNED,
     * and increments available_copies.
     */
    public BorrowRecord returnBook(Long recordId, LocalDate returnDate)
            throws ValidationException, BusinessRuleException, DatabaseException {
        InputValidator.validatePositiveId(recordId, "Borrow record ID");
        if (returnDate == null) {
            throw new ValidationException("Return date cannot be null.");
        }

        Connection conn = dbConfig.getConnection();
        try {
            conn.setAutoCommit(false);

            BorrowRecord record = borrowRecordDao.findByIdForUpdate(conn, recordId)
                    .orElseThrow(() -> new BusinessRuleException("Borrow record #" + recordId + " was not found."));
            if (record.getStatus() == LoanStatus.RETURNED) {
                throw new BusinessRuleException("Borrow record #" + recordId + " has already been returned.");
            }

            LibraryMember member = memberDao.findById(conn, record.getMemberId())
                    .orElseThrow(() -> new BusinessRuleException(
                            "Associated member #" + record.getMemberId() + " was not found."));
            BookItem book = bookDao.findByIdForUpdate(conn, record.getBookId())
                    .orElseThrow(() -> new BusinessRuleException(
                            "Associated book #" + record.getBookId() + " was not found."));

            BigDecimal fine = member.calculateOverdueFine(record.getDueDate(), returnDate);
            record.markReturned(returnDate, fine);

            boolean updatedRecord = borrowRecordDao.update(conn, record);
            if (!updatedRecord) {
                throw new BusinessRuleException("Failed to update borrow record #" + recordId + ".");
            }

            boolean incrementedStock = bookDao.incrementAvailableCopies(conn, record.getBookId());
            if (!incrementedStock) {
                throw new BusinessRuleException(
                        "Failed to restore available copy count for Book #" + record.getBookId() + ".");
            }

            conn.commit();
            record.attachDisplayMetadata(member.getFullName(), member.getMemberType(), book.getTitle(), book.getIsbn());
            return record;
        } catch (BusinessRuleException | DatabaseException ex) {
            rollbackQuietly(conn);
            throw ex;
        } catch (SQLException ex) {
            rollbackQuietly(conn);
            throw SqlExceptionTranslator.translate("Return book transaction", ex);
        } catch (RuntimeException ex) {
            rollbackQuietly(conn);
            throw ex;
        } finally {
            closeQuietly(conn);
        }
    }

    public List<BorrowRecord> getActiveLoans() throws DatabaseException {
        borrowRecordDao.markExpiredLoansOverdue(LocalDate.now());
        return borrowRecordDao.findActiveAndOverdueLoans();
    }

    public List<BorrowRecord> getOverdueLoansReport(LocalDate asOfDate)
            throws ValidationException, DatabaseException {
        if (asOfDate == null) {
            throw new ValidationException("Report date cannot be null.");
        }
        borrowRecordDao.markExpiredLoansOverdue(asOfDate);
        return borrowRecordDao.findOverdueLoans(asOfDate);
    }

    public List<BorrowRecord> getMemberBorrowingHistory(Long memberId)
            throws ValidationException, BusinessRuleException, DatabaseException {
        InputValidator.validatePositiveId(memberId, "Member ID");
        memberDao.findById(memberId)
                .orElseThrow(() -> new BusinessRuleException("Member #" + memberId + " was not found."));
        return borrowRecordDao.findHistoryByMember(memberId);
    }

    private void rollbackQuietly(Connection conn) {
        if (conn == null) {
            return;
        }
        try {
            if (!conn.getAutoCommit()) {
                conn.rollback();
            }
        } catch (SQLException ignored) {
            // Preserve original exception when rollback also fails
        }
    }

    private void closeQuietly(Connection conn) {
        if (conn == null) {
            return;
        }
        try {
            conn.setAutoCommit(true);
        } catch (SQLException ignored) {
            // Ignore cleanup reset failure
        }
        try {
            conn.close();
        } catch (SQLException ignored) {
            // Ignore connection close failure
        }
    }
}
