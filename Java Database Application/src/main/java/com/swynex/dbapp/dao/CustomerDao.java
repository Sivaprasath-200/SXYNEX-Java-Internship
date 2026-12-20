package com.swynex.dbapp.dao;

import com.swynex.dbapp.config.DatabaseConnectionManager;
import com.swynex.dbapp.exception.DatabaseException;
import com.swynex.dbapp.model.Customer;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC Data Access Object for {@link Customer} CRUD operations.
 * Uses {@link PreparedStatement} and {@code try-with-resources} throughout.
 */
public class CustomerDao {

    private static final String BASE_SELECT =
            "SELECT id, full_name, email, phone, created_at, updated_at FROM customers";

    private final DatabaseConnectionManager connectionManager;

    public CustomerDao(DatabaseConnectionManager connectionManager) {
        this.connectionManager = connectionManager;
    }

    public Customer create(Customer customer) {
        final String sql =
                "INSERT INTO customers (full_name, email, phone) VALUES (?, ?, ?)";
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, new String[]{"id"})) {

            ps.setString(1, customer.getFullName());
            ps.setString(2, customer.getEmail());
            ps.setString(3, customer.getPhone());

            int affected = ps.executeUpdate();
            if (affected == 0) {
                throw new DatabaseException("Creating customer failed: no rows inserted.");
            }

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int generatedId = keys.getInt(1);
                    return findById(generatedId).orElseGet(() -> {
                        customer.setId(generatedId);
                        return customer;
                    });
                }
                throw new DatabaseException("Creating customer failed: no generated ID returned.");
            }
        } catch (SQLException ex) {
            throw DatabaseException.fromSqlException("Create customer", ex);
        }
    }

    public Optional<Customer> findById(int id) {
        final String sql = BASE_SELECT + " WHERE id = ?";
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException ex) {
            throw DatabaseException.fromSqlException("Find customer by ID", ex);
        }
    }

    public List<Customer> findAll() {
        final String sql = BASE_SELECT + " ORDER BY id ASC";
        List<Customer> customers = new ArrayList<>();
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                customers.add(mapRow(rs));
            }
            return customers;
        } catch (SQLException ex) {
            throw DatabaseException.fromSqlException("List customers", ex);
        }
    }

    public List<Customer> search(String keyword) {
        final String sql = BASE_SELECT
                + " WHERE full_name ILIKE ? ESCAPE '\\' OR email ILIKE ? ESCAPE '\\'"
                + " ORDER BY id ASC";
        String escaped = escapeLike(keyword);
        String pattern = "%" + escaped + "%";
        List<Customer> customers = new ArrayList<>();

        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, pattern);
            ps.setString(2, pattern);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    customers.add(mapRow(rs));
                }
            }
            return customers;
        } catch (SQLException ex) {
            throw DatabaseException.fromSqlException("Search customers", ex);
        }
    }

    public boolean update(Customer customer) {
        final String sql =
                "UPDATE customers SET full_name = ?, email = ?, phone = ? WHERE id = ?";
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, customer.getFullName());
            ps.setString(2, customer.getEmail());
            ps.setString(3, customer.getPhone());
            ps.setInt(4, customer.getId());

            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw DatabaseException.fromSqlException("Update customer", ex);
        }
    }

    public boolean deleteById(int id) {
        final String sql = "DELETE FROM customers WHERE id = ?";
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw DatabaseException.fromSqlException("Delete customer", ex);
        }
    }

    private static Customer mapRow(ResultSet rs) throws SQLException {
        return new Customer(
                rs.getInt("id"),
                rs.getString("full_name"),
                rs.getString("email"),
                rs.getString("phone"),
                rs.getObject("created_at", OffsetDateTime.class),
                rs.getObject("updated_at", OffsetDateTime.class)
        );
    }

    private static String escapeLike(String input) {
        return input
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
    }
}
