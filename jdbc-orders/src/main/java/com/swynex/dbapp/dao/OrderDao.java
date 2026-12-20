package com.swynex.dbapp.dao;

import com.swynex.dbapp.config.DatabaseConnectionManager;
import com.swynex.dbapp.exception.DatabaseException;
import com.swynex.dbapp.model.Order;
import com.swynex.dbapp.model.OrderStatus;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC Data Access Object for {@link Order} CRUD operations.
 * Uses {@link PreparedStatement} and {@code try-with-resources} throughout.
 */
public class OrderDao {

    private static final String BASE_SELECT =
            "SELECT o.id, o.customer_id, c.full_name AS customer_name, "
                    + "o.product_name, o.quantity, o.unit_price, o.total_amount, "
                    + "o.status, o.notes, o.created_at, o.updated_at "
                    + "FROM orders o "
                    + "JOIN customers c ON o.customer_id = c.id";

    private final DatabaseConnectionManager connectionManager;

    public OrderDao(DatabaseConnectionManager connectionManager) {
        this.connectionManager = connectionManager;
    }

    public Order create(Order order) {
        final String sql =
                "INSERT INTO orders (customer_id, product_name, quantity, unit_price, total_amount, status, notes) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, new String[]{"id"})) {

            ps.setInt(1, order.getCustomerId());
            ps.setString(2, order.getProductName());
            ps.setInt(3, order.getQuantity());
            ps.setBigDecimal(4, order.getUnitPrice());
            ps.setBigDecimal(5, order.getTotalAmount());
            ps.setString(6, order.getStatus().name());
            if (order.getNotes() == null) {
                ps.setNull(7, Types.VARCHAR);
            } else {
                ps.setString(7, order.getNotes());
            }

            int affected = ps.executeUpdate();
            if (affected == 0) {
                throw new DatabaseException("Creating order failed: no rows inserted.");
            }

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int generatedId = keys.getInt(1);
                    return findById(generatedId).orElseGet(() -> {
                        order.setId(generatedId);
                        return order;
                    });
                }
                throw new DatabaseException("Creating order failed: no generated ID returned.");
            }
        } catch (SQLException ex) {
            throw DatabaseException.fromSqlException("Create order", ex);
        }
    }

    public Optional<Order> findById(int id) {
        final String sql = BASE_SELECT + " WHERE o.id = ?";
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
            throw DatabaseException.fromSqlException("Find order by ID", ex);
        }
    }

    public List<Order> findAll() {
        final String sql = BASE_SELECT + " ORDER BY o.id ASC";
        List<Order> orders = new ArrayList<>();
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                orders.add(mapRow(rs));
            }
            return orders;
        } catch (SQLException ex) {
            throw DatabaseException.fromSqlException("List orders", ex);
        }
    }

    public List<Order> findByStatus(OrderStatus status) {
        final String sql = BASE_SELECT + " WHERE o.status = ? ORDER BY o.id ASC";
        List<Order> orders = new ArrayList<>();
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, status.name());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    orders.add(mapRow(rs));
                }
            }
            return orders;
        } catch (SQLException ex) {
            throw DatabaseException.fromSqlException("Filter orders by status", ex);
        }
    }

    public List<Order> findByCustomerId(int customerId) {
        final String sql = BASE_SELECT + " WHERE o.customer_id = ? ORDER BY o.id ASC";
        List<Order> orders = new ArrayList<>();
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    orders.add(mapRow(rs));
                }
            }
            return orders;
        } catch (SQLException ex) {
            throw DatabaseException.fromSqlException("List orders by customer", ex);
        }
    }

    public boolean update(Order order) {
        final String sql =
                "UPDATE orders SET customer_id = ?, product_name = ?, quantity = ?, "
                        + "unit_price = ?, total_amount = ?, status = ?, notes = ? "
                        + "WHERE id = ?";
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, order.getCustomerId());
            ps.setString(2, order.getProductName());
            ps.setInt(3, order.getQuantity());
            ps.setBigDecimal(4, order.getUnitPrice());
            ps.setBigDecimal(5, order.getTotalAmount());
            ps.setString(6, order.getStatus().name());
            if (order.getNotes() == null) {
                ps.setNull(7, Types.VARCHAR);
            } else {
                ps.setString(7, order.getNotes());
            }
            ps.setInt(8, order.getId());

            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw DatabaseException.fromSqlException("Update order", ex);
        }
    }

    public boolean updateStatus(int orderId, OrderStatus status) {
        final String sql = "UPDATE orders SET status = ? WHERE id = ?";
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, status.name());
            ps.setInt(2, orderId);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw DatabaseException.fromSqlException("Update order status", ex);
        }
    }

    public boolean deleteById(int id) {
        final String sql = "DELETE FROM orders WHERE id = ?";
        try (Connection conn = connectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw DatabaseException.fromSqlException("Delete order", ex);
        }
    }

    private static Order mapRow(ResultSet rs) throws SQLException {
        return new Order(
                rs.getInt("id"),
                rs.getInt("customer_id"),
                rs.getString("customer_name"),
                rs.getString("product_name"),
                rs.getInt("quantity"),
                rs.getBigDecimal("unit_price"),
                rs.getBigDecimal("total_amount"),
                OrderStatus.fromString(rs.getString("status")),
                rs.getString("notes"),
                rs.getObject("created_at", OffsetDateTime.class),
                rs.getObject("updated_at", OffsetDateTime.class)
        );
    }
}
