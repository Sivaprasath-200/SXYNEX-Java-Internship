package com.swynex.dbapp.config;

import com.swynex.dbapp.exception.DatabaseException;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Manages JDBC connections using {@link DatabaseConfig} and translates
 * connection errors into clear {@link DatabaseException} instances.
 */
public class DatabaseConnectionManager {

    private static final int LOGIN_TIMEOUT_SECONDS = 10;

    private final DatabaseConfig config;

    public DatabaseConnectionManager(DatabaseConfig config) {
        this.config = config;
        DriverManager.setLoginTimeout(LOGIN_TIMEOUT_SECONDS);
    }

    /**
     * Opens a new JDBC connection. Callers should wrap the returned {@link Connection}
     * in a {@code try-with-resources} block.
     */
    public Connection getConnection() {
        try {
            return DriverManager.getConnection(
                    config.getUrl(),
                    config.getUsername(),
                    config.getPassword()
            );
        } catch (SQLException ex) {
            throw DatabaseException.fromSqlException("Database connection", ex);
        }
    }

    /**
     * Verifies database connectivity and confirms that the required schema tables exist.
     */
    public void verifyConnectionAndSchema() {
        final String checkSql =
                "SELECT "
                        + "to_regclass('public.customers') IS NOT NULL AS has_customers, "
                        + "to_regclass('public.orders') IS NOT NULL AS has_orders";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(checkSql);
             ResultSet rs = ps.executeQuery()) {

            if (rs.next()) {
                boolean hasCustomers = rs.getBoolean("has_customers");
                boolean hasOrders = rs.getBoolean("has_orders");
                if (!hasCustomers || !hasOrders) {
                    throw new DatabaseException(
                            "Connected to PostgreSQL, but required tables ('customers', 'orders') are missing. "
                                    + "Please run sql/schema.sql first.");
                }
            }
        } catch (SQLException ex) {
            throw DatabaseException.fromSqlException("Database schema verification", ex);
        }
    }
}
