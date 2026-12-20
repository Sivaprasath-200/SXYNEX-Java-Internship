package com.swynex.library.dao;

import com.swynex.library.config.DatabaseConfig;
import com.swynex.library.config.SqlExceptionTranslator;
import com.swynex.library.exception.DatabaseException;
import com.swynex.library.model.BookItem;
import com.swynex.library.model.BookItemType;
import com.swynex.library.model.PhysicalBook;
import com.swynex.library.model.ReferenceBook;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC repository for {@link BookItem} entities backed by the {@code books} table.
 */
public class BookDao implements BaseRepository<BookItem, Long> {

    private final DatabaseConfig dbConfig;

    public BookDao(DatabaseConfig dbConfig) {
        this.dbConfig = dbConfig;
    }

    @Override
    public BookItem save(BookItem book) throws DatabaseException {
        String sql = "INSERT INTO books (isbn, title, author, category, item_type, total_copies, "
                + "available_copies, shelf_location) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = dbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, book.getIsbn());
            ps.setString(2, book.getTitle());
            ps.setString(3, book.getAuthor());
            ps.setString(4, book.getCategory());
            ps.setString(5, book.getItemType().name());
            ps.setInt(6, book.getTotalCopies());
            ps.setInt(7, book.getAvailableCopies());
            ps.setString(8, book.getShelfLocation());

            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    book.setId(keys.getLong(1));
                }
            }
            return book;
        } catch (SQLException ex) {
            throw SqlExceptionTranslator.translate("Save book", ex);
        }
    }

    @Override
    public Optional<BookItem> findById(Long id) throws DatabaseException {
        String sql = "SELECT book_id, isbn, title, author, category, item_type, total_copies, "
                + "available_copies, shelf_location, created_at, updated_at FROM books WHERE book_id = ?";
        try (Connection conn = dbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException ex) {
            throw SqlExceptionTranslator.translate("Find book by ID", ex);
        }
    }

    /**
     * Fetches and row-locks a book record inside an active transaction to prevent concurrent stock races.
     */
    public Optional<BookItem> findByIdForUpdate(Connection conn, Long id) throws DatabaseException {
        String sql = "SELECT book_id, isbn, title, author, category, item_type, total_copies, "
                + "available_copies, shelf_location, created_at, updated_at FROM books "
                + "WHERE book_id = ? FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException ex) {
            throw SqlExceptionTranslator.translate("Lock book for update", ex);
        }
    }

    public Optional<BookItem> findByIsbn(String isbn) throws DatabaseException {
        String sql = "SELECT book_id, isbn, title, author, category, item_type, total_copies, "
                + "available_copies, shelf_location, created_at, updated_at FROM books "
                + "WHERE UPPER(isbn) = UPPER(?)";
        try (Connection conn = dbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, isbn);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException ex) {
            throw SqlExceptionTranslator.translate("Find book by ISBN", ex);
        }
    }

    @Override
    public List<BookItem> findAll() throws DatabaseException {
        String sql = "SELECT book_id, isbn, title, author, category, item_type, total_copies, "
                + "available_copies, shelf_location, created_at, updated_at FROM books ORDER BY book_id ASC";
        List<BookItem> books = new ArrayList<>();
        try (Connection conn = dbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                books.add(mapRow(rs));
            }
            return books;
        } catch (SQLException ex) {
            throw SqlExceptionTranslator.translate("List all books", ex);
        }
    }

    public List<BookItem> search(String keyword) throws DatabaseException {
        String sql = "SELECT book_id, isbn, title, author, category, item_type, total_copies, "
                + "available_copies, shelf_location, created_at, updated_at FROM books "
                + "WHERE LOWER(title) LIKE LOWER(?) OR LOWER(author) LIKE LOWER(?) OR UPPER(isbn) LIKE UPPER(?) "
                + "ORDER BY book_id ASC";
        String pattern = "%" + keyword + "%";
        List<BookItem> books = new ArrayList<>();
        try (Connection conn = dbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, pattern);
            ps.setString(2, pattern);
            ps.setString(3, pattern);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    books.add(mapRow(rs));
                }
            }
            return books;
        } catch (SQLException ex) {
            throw SqlExceptionTranslator.translate("Search catalog", ex);
        }
    }

    @Override
    public boolean update(BookItem book) throws DatabaseException {
        String sql = "UPDATE books SET isbn = ?, title = ?, author = ?, category = ?, item_type = ?, "
                + "total_copies = ?, available_copies = ?, shelf_location = ?, updated_at = CURRENT_TIMESTAMP "
                + "WHERE book_id = ?";
        try (Connection conn = dbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, book.getIsbn());
            ps.setString(2, book.getTitle());
            ps.setString(3, book.getAuthor());
            ps.setString(4, book.getCategory());
            ps.setString(5, book.getItemType().name());
            ps.setInt(6, book.getTotalCopies());
            ps.setInt(7, book.getAvailableCopies());
            ps.setString(8, book.getShelfLocation());
            ps.setLong(9, book.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw SqlExceptionTranslator.translate("Update book", ex);
        }
    }

    public boolean updateCopyCounts(Long bookId, int totalCopies, int availableCopies) throws DatabaseException {
        String sql = "UPDATE books SET total_copies = ?, available_copies = ?, updated_at = CURRENT_TIMESTAMP "
                + "WHERE book_id = ?";
        try (Connection conn = dbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, totalCopies);
            ps.setInt(2, availableCopies);
            ps.setLong(3, bookId);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw SqlExceptionTranslator.translate("Update book copy counts", ex);
        }
    }

    public boolean decrementAvailableCopies(Connection conn, Long bookId) throws DatabaseException {
        String sql = "UPDATE books SET available_copies = available_copies - 1, updated_at = CURRENT_TIMESTAMP "
                + "WHERE book_id = ? AND available_copies > 0";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, bookId);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw SqlExceptionTranslator.translate("Decrement available book copies", ex);
        }
    }

    public boolean incrementAvailableCopies(Connection conn, Long bookId) throws DatabaseException {
        String sql = "UPDATE books SET available_copies = available_copies + 1, updated_at = CURRENT_TIMESTAMP "
                + "WHERE book_id = ? AND available_copies < total_copies";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, bookId);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw SqlExceptionTranslator.translate("Increment available book copies", ex);
        }
    }

    @Override
    public boolean deleteById(Long id) throws DatabaseException {
        String sql = "DELETE FROM books WHERE book_id = ?";
        try (Connection conn = dbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw SqlExceptionTranslator.translate("Delete book", ex);
        }
    }

    private BookItem mapRow(ResultSet rs) throws SQLException {
        Long id = rs.getLong("book_id");
        String isbn = rs.getString("isbn");
        String title = rs.getString("title");
        String author = rs.getString("author");
        String category = rs.getString("category");
        BookItemType itemType = BookItemType.valueOf(rs.getString("item_type"));
        int totalCopies = rs.getInt("total_copies");
        int availableCopies = rs.getInt("available_copies");
        String shelfLocation = rs.getString("shelf_location");
        LocalDateTime createdAt = toLocalDateTime(rs.getTimestamp("created_at"));
        LocalDateTime updatedAt = toLocalDateTime(rs.getTimestamp("updated_at"));

        return switch (itemType) {
            case PHYSICAL -> new PhysicalBook(
                    id, isbn, title, author, category, totalCopies, availableCopies, shelfLocation, createdAt, updatedAt);
            case REFERENCE -> new ReferenceBook(
                    id, isbn, title, author, category, totalCopies, availableCopies, shelfLocation, createdAt, updatedAt);
        };
    }

    private LocalDateTime toLocalDateTime(Timestamp ts) {
        return ts != null ? ts.toLocalDateTime() : null;
    }
}
