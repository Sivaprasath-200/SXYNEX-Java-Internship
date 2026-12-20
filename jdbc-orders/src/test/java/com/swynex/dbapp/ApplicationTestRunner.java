package com.swynex.dbapp;

import com.swynex.dbapp.config.DatabaseConfig;
import com.swynex.dbapp.config.DatabaseConnectionManager;
import com.swynex.dbapp.dao.CustomerDao;
import com.swynex.dbapp.dao.OrderDao;
import com.swynex.dbapp.exception.DatabaseException;
import com.swynex.dbapp.exception.ValidationException;
import com.swynex.dbapp.model.Customer;
import com.swynex.dbapp.model.Order;
import com.swynex.dbapp.model.OrderStatus;
import com.swynex.dbapp.service.OrderManagementService;
import com.swynex.dbapp.util.InputValidator;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

/**
 * Self-contained test runner verifying input validation, configuration precedence,
 * SQLState error translation, and (when {@code --integration} is passed) live PostgreSQL CRUD.
 */
public class ApplicationTestRunner {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) throws Exception {
        testValidationRules();
        testOrderStatusParsing();
        testSqlExceptionTranslation();
        testDatabaseConfigPrecedenceAndMissingCredentials();
        testServiceCalculations();

        boolean runIntegration = args.length > 0 && "--integration".equalsIgnoreCase(args[0]);
        if (runIntegration) {
            testLiveCrudIntegration();
        } else {
            System.out.println("[INFO] Skipping live PostgreSQL integration test (pass --integration to run).");
        }

        System.out.printf("%nTest summary: %d passed, %d failed%n", passed, failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void testValidationRules() {
        check("requireNonBlank trims valid string", () -> {
            assertEquals("Alice Smith", InputValidator.requireNonBlank("  Alice Smith  ", "Name", 50));
        });
        checkThrows("requireNonBlank rejects blank string", ValidationException.class,
                () -> InputValidator.requireNonBlank("   ", "Name", 50));
        checkThrows("requireNonBlank rejects oversized string", ValidationException.class,
                () -> InputValidator.requireNonBlank("abcdef", "Code", 4));

        check("validateEmail normalizes lowercase", () -> {
            assertEquals("user@example.com", InputValidator.validateEmail("  User@Example.COM "));
        });
        checkThrows("validateEmail rejects invalid email", ValidationException.class,
                () -> InputValidator.validateEmail("not-an-email"));

        check("validatePhone accepts valid format", () -> {
            assertEquals("+91-9876543210", InputValidator.validatePhone("+91-9876543210"));
        });
        checkThrows("validatePhone rejects short/invalid phone", ValidationException.class,
                () -> InputValidator.validatePhone("123"));

        check("parsePositiveInt parses valid integer", () -> {
            assertEquals(42, InputValidator.parsePositiveInt(" 42 ", "Order ID"));
        });
        checkThrows("parsePositiveInt rejects zero", ValidationException.class,
                () -> InputValidator.parsePositiveInt("0", "Order ID"));
        checkThrows("parsePositiveInt rejects negative", ValidationException.class,
                () -> InputValidator.parsePositiveInt("-5", "Order ID"));
        checkThrows("parsePositiveInt rejects non-numeric", ValidationException.class,
                () -> InputValidator.parsePositiveInt("abc", "Order ID"));

        check("parsePositiveAmount scales to 2 decimals", () -> {
            assertEquals(new BigDecimal("19.99"), InputValidator.parsePositiveAmount("19.994", "Unit price"));
        });
        checkThrows("parsePositiveAmount rejects zero", ValidationException.class,
                () -> InputValidator.parsePositiveAmount("0.00", "Unit price"));
        checkThrows("parsePositiveAmount rejects negative", ValidationException.class,
                () -> InputValidator.parsePositiveAmount("-10.50", "Unit price"));
    }

    private static void testOrderStatusParsing() {
        check("OrderStatus.fromString is case-insensitive", () -> {
            assertEquals(OrderStatus.CONFIRMED, OrderStatus.fromString(" confirmed "));
            assertEquals(OrderStatus.SHIPPED, OrderStatus.fromString("Shipped"));
        });
        checkThrows("OrderStatus.fromString rejects unknown status", ValidationException.class,
                () -> OrderStatus.fromString("UNKNOWN_STATUS"));
    }

    private static void testSqlExceptionTranslation() {
        check("DatabaseException maps duplicate key 23505", () -> {
            SQLException sqlEx = new SQLException("duplicate key", "23505");
            DatabaseException dbEx = DatabaseException.fromSqlException("Create customer", sqlEx);
            assertEquals("23505", dbEx.getSqlState());
            assertTrue(dbEx.getMessage().contains("already exists"), "Expected friendly duplicate message");
        });
        check("DatabaseException maps connection error 08001", () -> {
            SQLException sqlEx = new SQLException("connection refused", "08001");
            DatabaseException dbEx = DatabaseException.fromSqlException("Database connection", sqlEx);
            assertTrue(dbEx.getMessage().contains("Could not connect"), "Expected connection error guidance");
        });
    }

    private static void testDatabaseConfigPrecedenceAndMissingCredentials() throws IOException {
        Path tempDir = Files.createTempDirectory("swynex-config-test");
        try {
            Path envFile = tempDir.resolve(".env");
            Path propsFile = tempDir.resolve("db.properties");
            Files.writeString(propsFile,
                    "db.url=jdbc:postgresql://localhost:5432/from_props\n"
                            + "db.username=props_user\n"
                            + "db.password=props_pass\n");
            Files.writeString(envFile,
                    "DB_URL=jdbc:postgresql://localhost:5432/from_dotenv\n"
                            + "DB_USER=dotenv_user\n"
                            + "DB_PASSWORD=dotenv_pass\n");

            check("Environment variables override .env and properties", () -> {
                DatabaseConfig cfg = loadWithAccessor(envFile, propsFile, Map.of(
                        "DB_URL", "jdbc:postgresql://localhost:5432/from_env",
                        "DB_USER", "env_user",
                        "DB_PASSWORD", "env_pass"
                ));
                assertEquals("jdbc:postgresql://localhost:5432/from_env", cfg.getUrl());
                assertEquals("env_user", cfg.getUsername());
                assertEquals("env_pass", cfg.getPassword());
            });

            check(".env overrides properties file", () -> {
                DatabaseConfig cfg = loadWithAccessor(envFile, propsFile, Map.of());
                assertEquals("jdbc:postgresql://localhost:5432/from_dotenv", cfg.getUrl());
                assertEquals("dotenv_user", cfg.getUsername());
            });

            checkThrows("Placeholder password is rejected", IllegalStateException.class,
                    () -> new DatabaseConfig("jdbc:postgresql://localhost:5432/db", "postgres", "your_postgres_password"));
        } finally {
            Files.deleteIfExists(tempDir.resolve(".env"));
            Files.deleteIfExists(tempDir.resolve("db.properties"));
            Files.deleteIfExists(tempDir);
        }
    }

    private static DatabaseConfig loadWithAccessor(Path envFile, Path propsFile, Map<String, String> env) {
        try {
            var method = DatabaseConfig.class.getDeclaredMethod(
                    "load", Path.class, Path.class, Map.class);
            method.setAccessible(true);
            return (DatabaseConfig) method.invoke(null, envFile, propsFile, env);
        } catch (Exception ex) {
            if (ex.getCause() instanceof RuntimeException re) {
                throw re;
            }
            throw new RuntimeException(ex);
        }
    }

    private static void testServiceCalculations() {
        check("calculateTotal multiplies price and quantity accurately", () -> {
            BigDecimal total = OrderManagementService.calculateTotal(new BigDecimal("49.95"), 3);
            assertEquals(new BigDecimal("149.85"), total);
        });
    }

    private static void testLiveCrudIntegration() {
        check("Live PostgreSQL CRUD round-trip (Customer + Order)", () -> {
            DatabaseConfig cfg = DatabaseConfig.load();
            DatabaseConnectionManager cm = new DatabaseConnectionManager(cfg);
            cm.verifyConnectionAndSchema();

            OrderManagementService service = new OrderManagementService(
                    new CustomerDao(cm),
                    new OrderDao(cm)
            );

            String uniqueEmail = "integration." + System.currentTimeMillis() + "@example.com";
            Customer createdCust = service.createCustomer("Test Runner", uniqueEmail, "+91-9000000001");
            assertTrue(createdCust.getId() > 0, "Customer ID should be generated");

            Customer updatedCust = service.updateCustomer(
                    createdCust.getId(), "Test Runner Updated", uniqueEmail, "+91-9000000002");
            assertEquals("Test Runner Updated", updatedCust.getFullName());

            Order createdOrder = service.createOrder(
                    createdCust.getId(), "Integration Widget", 4,
                    new BigDecimal("25.50"), OrderStatus.PENDING, "Automated test");
            assertEquals(new BigDecimal("102.00"), createdOrder.getTotalAmount());

            Order statusUpdated = service.updateOrderStatus(createdOrder.getId(), OrderStatus.CONFIRMED);
            assertEquals(OrderStatus.CONFIRMED, statusUpdated.getStatus());

            List<Order> byCustomer = service.listOrdersByCustomer(createdCust.getId());
            assertTrue(byCustomer.size() == 1, "Expected 1 order for test customer");

            service.deleteOrder(createdOrder.getId());
            service.deleteCustomer(createdCust.getId());
        });
    }

    private static void check(String name, ThrowingRunnable action) {
        try {
            action.run();
            passed++;
            System.out.println("[PASS] " + name);
        } catch (Throwable ex) {
            failed++;
            System.out.println("[FAIL] " + name + " -> " + ex.getMessage());
        }
    }

    private static void checkThrows(String name, Class<? extends Throwable> expected, ThrowingRunnable action) {
        try {
            action.run();
            failed++;
            System.out.println("[FAIL] " + name + " -> Expected " + expected.getSimpleName() + " but nothing was thrown.");
        } catch (Throwable ex) {
            if (expected.isInstance(ex)) {
                passed++;
                System.out.println("[PASS] " + name);
            } else {
                failed++;
                System.out.println("[FAIL] " + name + " -> Expected " + expected.getSimpleName()
                        + " but got " + ex.getClass().getSimpleName() + ": " + ex.getMessage());
            }
        }
    }

    private static void assertEquals(Object expected, Object actual) {
        if (!java.util.Objects.equals(expected, actual)) {
            throw new AssertionError("Expected <" + expected + "> but was <" + actual + ">");
        }
    }

    private static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    @FunctionalInterface
    private interface ThrowingRunnable {
        void run() throws Exception;
    }
}
