package com.swynex.library.dao;

import com.swynex.library.config.DatabaseConfig;
import com.swynex.library.config.SqlExceptionTranslator;
import com.swynex.library.exception.DatabaseException;
import com.swynex.library.model.FacultyMember;
import com.swynex.library.model.LibraryMember;
import com.swynex.library.model.MemberType;
import com.swynex.library.model.StudentMember;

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
 * JDBC repository for {@link LibraryMember} entities backed by the {@code members} table.
 */
public class MemberDao implements BaseRepository<LibraryMember, Long> {

    private final DatabaseConfig dbConfig;

    public MemberDao(DatabaseConfig dbConfig) {
        this.dbConfig = dbConfig;
    }

    @Override
    public LibraryMember save(LibraryMember member) throws DatabaseException {
        String sql = "INSERT INTO members (full_name, email, phone, member_type, active) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = dbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, member.getFullName());
            ps.setString(2, member.getEmail());
            ps.setString(3, member.getPhone());
            ps.setString(4, member.getMemberType().name());
            ps.setBoolean(5, member.isActive());

            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    member.setId(keys.getLong(1));
                }
            }
            return member;
        } catch (SQLException ex) {
            throw SqlExceptionTranslator.translate("Save member", ex);
        }
    }

    @Override
    public Optional<LibraryMember> findById(Long id) throws DatabaseException {
        try (Connection conn = dbConfig.getConnection()) {
            return findById(conn, id);
        } catch (SQLException ex) {
            throw SqlExceptionTranslator.translate("Find member by ID", ex);
        }
    }

    public Optional<LibraryMember> findById(Connection conn, Long id) throws DatabaseException {
        String sql = "SELECT member_id, full_name, email, phone, member_type, active, created_at, updated_at "
                + "FROM members WHERE member_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException ex) {
            throw SqlExceptionTranslator.translate("Find member by ID", ex);
        }
    }

    public Optional<LibraryMember> findByEmail(String email) throws DatabaseException {
        String sql = "SELECT member_id, full_name, email, phone, member_type, active, created_at, updated_at "
                + "FROM members WHERE LOWER(email) = LOWER(?)";
        try (Connection conn = dbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException ex) {
            throw SqlExceptionTranslator.translate("Find member by email", ex);
        }
    }

    @Override
    public List<LibraryMember> findAll() throws DatabaseException {
        String sql = "SELECT member_id, full_name, email, phone, member_type, active, created_at, updated_at "
                + "FROM members ORDER BY member_id ASC";
        List<LibraryMember> members = new ArrayList<>();
        try (Connection conn = dbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                members.add(mapRow(rs));
            }
            return members;
        } catch (SQLException ex) {
            throw SqlExceptionTranslator.translate("List all members", ex);
        }
    }

    public List<LibraryMember> searchByNameOrEmail(String keyword) throws DatabaseException {
        String sql = "SELECT member_id, full_name, email, phone, member_type, active, created_at, updated_at "
                + "FROM members WHERE LOWER(full_name) LIKE LOWER(?) OR LOWER(email) LIKE LOWER(?) "
                + "ORDER BY member_id ASC";
        String pattern = "%" + keyword + "%";
        List<LibraryMember> results = new ArrayList<>();
        try (Connection conn = dbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, pattern);
            ps.setString(2, pattern);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    results.add(mapRow(rs));
                }
            }
            return results;
        } catch (SQLException ex) {
            throw SqlExceptionTranslator.translate("Search members", ex);
        }
    }

    @Override
    public boolean update(LibraryMember member) throws DatabaseException {
        String sql = "UPDATE members SET full_name = ?, email = ?, phone = ?, member_type = ?, active = ?, "
                + "updated_at = CURRENT_TIMESTAMP WHERE member_id = ?";
        try (Connection conn = dbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, member.getFullName());
            ps.setString(2, member.getEmail());
            ps.setString(3, member.getPhone());
            ps.setString(4, member.getMemberType().name());
            ps.setBoolean(5, member.isActive());
            ps.setLong(6, member.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw SqlExceptionTranslator.translate("Update member", ex);
        }
    }

    public boolean updateContactInfo(Long memberId, String email, String phone) throws DatabaseException {
        String sql = "UPDATE members SET email = ?, phone = ?, updated_at = CURRENT_TIMESTAMP WHERE member_id = ?";
        try (Connection conn = dbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email);
            ps.setString(2, phone);
            ps.setLong(3, memberId);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw SqlExceptionTranslator.translate("Update member contact info", ex);
        }
    }

    public boolean deactivate(Long memberId) throws DatabaseException {
        String sql = "UPDATE members SET active = FALSE, updated_at = CURRENT_TIMESTAMP WHERE member_id = ?";
        try (Connection conn = dbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, memberId);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw SqlExceptionTranslator.translate("Deactivate member", ex);
        }
    }

    @Override
    public boolean deleteById(Long id) throws DatabaseException {
        String sql = "DELETE FROM members WHERE member_id = ?";
        try (Connection conn = dbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw SqlExceptionTranslator.translate("Delete member", ex);
        }
    }

    private LibraryMember mapRow(ResultSet rs) throws SQLException {
        Long id = rs.getLong("member_id");
        String fullName = rs.getString("full_name");
        String email = rs.getString("email");
        String phone = rs.getString("phone");
        MemberType type = MemberType.valueOf(rs.getString("member_type"));
        boolean active = rs.getBoolean("active");
        LocalDateTime createdAt = toLocalDateTime(rs.getTimestamp("created_at"));
        LocalDateTime updatedAt = toLocalDateTime(rs.getTimestamp("updated_at"));

        return switch (type) {
            case STUDENT -> new StudentMember(id, fullName, email, phone, active, createdAt, updatedAt);
            case FACULTY -> new FacultyMember(id, fullName, email, phone, active, createdAt, updatedAt);
        };
    }

    private LocalDateTime toLocalDateTime(Timestamp ts) {
        return ts != null ? ts.toLocalDateTime() : null;
    }
}
