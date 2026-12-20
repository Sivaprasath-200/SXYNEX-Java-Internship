package com.swynex.library.dao;

import com.swynex.library.config.DatabaseConfig;
import com.swynex.library.config.SqlExceptionTranslator;
import com.swynex.library.exception.DatabaseException;
import com.swynex.library.model.BorrowRecord;
import com.swynex.library.model.LoanStatus;
import com.swynex.library.model.MemberType;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC repository for {@link BorrowRecord} entities backed by {@code borrow_records}.
 */
public class BorrowRecordDao implements BaseRepository<BorrowRecord, Long> {

    private static final String BASE_JOIN_SELECT =
            "SELECT br.record_id, br.member_id, br.book_id, br.issue_date, br.due_date, "
                    + "br.return_date, br.fine_amount, br.status, br.created_at, br.updated_at, "
                    + "m.full_name AS member_name, m.member_type AS member_type, "
                    + "b.title AS book_title, b.isbn AS book_isbn "
                    + "FROM borrow_records br "
                    + "JOIN members m ON br.member_id = m.member_id "
                    + "JOIN books b ON br.book_id = b.book_id ";

    private final DatabaseConfig dbConfig;

    public BorrowRecordDao(DatabaseConfig dbConfig) {
        this.dbConfig = dbConfig;
    }

    @Override
    public BorrowRecord save(BorrowRecord record) throws DatabaseException {
        try (Connection conn = dbConfig.getConnection()) {
            return save(conn, record);
        } catch (SQLException ex) {
            throw SqlExceptionTranslator.translate("Save borrow record", ex);
        }
    }

    public BorrowRecord save(Connection conn, BorrowRecord record) throws DatabaseException {
        String sql = "INSERT INTO borrow_records (member_id, book_id, issue_date, due_date, "
                + "return_date, fine_amount, status) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, record.getMemberId());
            ps.setLong(2, record.getBookId());
            ps.setDate(3, Date.valueOf(record.getIssueDate()));
            ps.setDate(4, Date.valueOf(record.getDueDate()));
            if (record.getReturnDate() != null) {
                ps.setDate(5, Date.valueOf(record.getReturnDate()));
            } else {
                ps.setNull(5, Types.DATE);
            }
            ps.setBigDecimal(6, record.getFineAmount());
            ps.setString(7, record.getStatus().name());

            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    record.setId(keys.getLong(1));
                }
            }
            return record;
        } catch (SQLException ex) {
            throw SqlExceptionTranslator.translate("Save borrow record", ex);
        }
    }

    @Override
    public Optional<BorrowRecord> findById(Long id) throws DatabaseException {
        String sql = BASE_JOIN_SELECT + "WHERE br.record_id = ?";
        try (Connection conn = dbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapJoinedRow(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException ex) {
            throw SqlExceptionTranslator.translate("Find borrow record by ID", ex);
        }
    }

    public Optional<BorrowRecord> findByIdForUpdate(Connection conn, Long id) throws DatabaseException {
        String sql = "SELECT record_id, member_id, book_id, issue_date, due_date, return_date, "
                + "fine_amount, status, created_at, updated_at FROM borrow_records "
                + "WHERE record_id = ? FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapBaseRow(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException ex) {
            throw SqlExceptionTranslator.translate("Lock borrow record for update", ex);
        }
    }

    @Override
    public List<BorrowRecord> findAll() throws DatabaseException {
        String sql = BASE_JOIN_SELECT + "ORDER BY br.record_id DESC";
        return queryJoinedList(sql, "List all borrow records");
    }

    public List<BorrowRecord> findActiveAndOverdueLoans() throws DatabaseException {
        String sql = BASE_JOIN_SELECT
                + "WHERE br.status IN ('ACTIVE', 'OVERDUE') ORDER BY br.due_date ASC, br.record_id ASC";
        return queryJoinedList(sql, "List active loans");
    }

    public List<BorrowRecord> findOverdueLoans(LocalDate asOfDate) throws DatabaseException {
        String sql = BASE_JOIN_SELECT
                + "WHERE br.status IN ('ACTIVE', 'OVERDUE') AND br.due_date < ? "
                + "ORDER BY br.due_date ASC, br.record_id ASC";
        List<BorrowRecord> records = new ArrayList<>();
        try (Connection conn = dbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(asOfDate));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    records.add(mapJoinedRow(rs));
                }
            }
            return records;
        } catch (SQLException ex) {
            throw SqlExceptionTranslator.translate("Fetch overdue loans report", ex);
        }
    }

    public List<BorrowRecord> findHistoryByMember(Long memberId) throws DatabaseException {
        String sql = BASE_JOIN_SELECT + "WHERE br.member_id = ? ORDER BY br.issue_date DESC, br.record_id DESC";
        List<BorrowRecord> records = new ArrayList<>();
        try (Connection conn = dbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, memberId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    records.add(mapJoinedRow(rs));
                }
            }
            return records;
        } catch (SQLException ex) {
            throw SqlExceptionTranslator.translate("Fetch member borrowing history", ex);
        }
    }

    public int countOpenLoansByMember(Connection conn, Long memberId) throws DatabaseException {
        String sql = "SELECT COUNT(*) FROM borrow_records WHERE member_id = ? AND status IN ('ACTIVE', 'OVERDUE')";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, memberId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException ex) {
            throw SqlExceptionTranslator.translate("Count open member loans", ex);
        }
    }

    public boolean hasOpenLoanForBook(Connection conn, Long memberId, Long bookId) throws DatabaseException {
        String sql = "SELECT 1 FROM borrow_records "
                + "WHERE member_id = ? AND book_id = ? AND status IN ('ACTIVE', 'OVERDUE') LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, memberId);
            ps.setLong(2, bookId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException ex) {
            throw SqlExceptionTranslator.translate("Check existing loan for book", ex);
        }
    }

    public int markExpiredLoansOverdue(LocalDate asOfDate) throws DatabaseException {
        String sql = "UPDATE borrow_records SET status = 'OVERDUE', updated_at = CURRENT_TIMESTAMP "
                + "WHERE status = 'ACTIVE' AND due_date < ?";
        try (Connection conn = dbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(asOfDate));
            return ps.executeUpdate();
        } catch (SQLException ex) {
            throw SqlExceptionTranslator.translate("Sync overdue loan statuses", ex);
        }
    }

    @Override
    public boolean update(BorrowRecord record) throws DatabaseException {
        try (Connection conn = dbConfig.getConnection()) {
            return update(conn, record);
        } catch (SQLException ex) {
            throw SqlExceptionTranslator.translate("Update borrow record", ex);
        }
    }

    public boolean update(Connection conn, BorrowRecord record) throws DatabaseException {
        String sql = "UPDATE borrow_records SET return_date = ?, fine_amount = ?, status = ?, "
                + "updated_at = CURRENT_TIMESTAMP WHERE record_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            if (record.getReturnDate() != null) {
                ps.setDate(1, Date.valueOf(record.getReturnDate()));
            } else {
                ps.setNull(1, Types.DATE);
            }
            ps.setBigDecimal(2, record.getFineAmount());
            ps.setString(3, record.getStatus().name());
            ps.setLong(4, record.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw SqlExceptionTranslator.translate("Update borrow record", ex);
        }
    }

    @Override
    public boolean deleteById(Long id) throws DatabaseException {
        String sql = "DELETE FROM borrow_records WHERE record_id = ?";
        try (Connection conn = dbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw SqlExceptionTranslator.translate("Delete borrow record", ex);
        }
    }

    private List<BorrowRecord> queryJoinedList(String sql, String operation) throws DatabaseException {
        List<BorrowRecord> records = new ArrayList<>();
        try (Connection conn = dbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                records.add(mapJoinedRow(rs));
            }
            return records;
        } catch (SQLException ex) {
            throw SqlExceptionTranslator.translate(operation, ex);
        }
    }

    private BorrowRecord mapBaseRow(ResultSet rs) throws SQLException {
        Long id = rs.getLong("record_id");
        Long memberId = rs.getLong("member_id");
        Long bookId = rs.getLong("book_id");
        LocalDate issueDate = rs.getDate("issue_date").toLocalDate();
        LocalDate dueDate = rs.getDate("due_date").toLocalDate();
        Date retSqlDate = rs.getDate("return_date");
        LocalDate returnDate = retSqlDate != null ? retSqlDate.toLocalDate() : null;
        BigDecimal fineAmount = rs.getBigDecimal("fine_amount");
        LoanStatus status = LoanStatus.valueOf(rs.getString("status"));
        LocalDateTime createdAt = toLocalDateTime(rs.getTimestamp("created_at"));
        LocalDateTime updatedAt = toLocalDateTime(rs.getTimestamp("updated_at"));

        return new BorrowRecord(
                id, memberId, bookId, issueDate, dueDate, returnDate, fineAmount, status, createdAt, updatedAt);
    }

    private BorrowRecord mapJoinedRow(ResultSet rs) throws SQLException {
        BorrowRecord record = mapBaseRow(rs);
        String memberName = rs.getString("member_name");
        MemberType memberType = MemberType.valueOf(rs.getString("member_type"));
        String bookTitle = rs.getString("book_title");
        String bookIsbn = rs.getString("book_isbn");
        record.attachDisplayMetadata(memberName, memberType, bookTitle, bookIsbn);
        return record;
    }

    private LocalDateTime toLocalDateTime(Timestamp ts) {
        return ts != null ? ts.toLocalDateTime() : null;
    }
}
