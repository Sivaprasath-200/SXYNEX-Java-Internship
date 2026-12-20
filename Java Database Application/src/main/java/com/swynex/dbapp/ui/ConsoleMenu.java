package com.swynex.dbapp.ui;

import com.swynex.dbapp.exception.DatabaseException;
import com.swynex.dbapp.exception.ValidationException;
import com.swynex.dbapp.model.Customer;
import com.swynex.dbapp.model.Order;
import com.swynex.dbapp.model.OrderStatus;
import com.swynex.dbapp.service.OrderManagementService;
import com.swynex.dbapp.util.InputValidator;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Scanner;

/**
 * Interactive console menu for managing Customers and Orders via JDBC CRUD operations.
 */
public class ConsoleMenu {

    private static final DateTimeFormatter TS_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final OrderManagementService service;
    private final Scanner scanner;

    public ConsoleMenu(OrderManagementService service, Scanner scanner) {
        this.service = service;
        this.scanner = scanner;
    }

    public void run() {
        boolean running = true;
        while (running) {
            printMenu();
            String choice = prompt("Select an option (0-10): ").trim();
            try {
                switch (choice) {
                    case "1" -> handleCreateCustomer();
                    case "2" -> handleListCustomers();
                    case "3" -> handleSearchCustomers();
                    case "4" -> handleUpdateCustomer();
                    case "5" -> handleDeleteCustomer();
                    case "6" -> handleCreateOrder();
                    case "7" -> handleListOrders();
                    case "8" -> handleFindOrFilterOrders();
                    case "9" -> handleUpdateOrder();
                    case "10" -> handleDeleteOrder();
                    case "0" -> {
                        System.out.println("\nExiting SWYNEX Order Management System. Goodbye!");
                        running = false;
                    }
                    default -> System.out.println("[WARN] Invalid choice '" + choice + "'. Enter a number between 0 and 10.");
                }
            } catch (ValidationException ex) {
                System.out.println("\n[VALIDATION ERROR] " + ex.getMessage());
            } catch (DatabaseException ex) {
                System.out.println("\n[DATABASE ERROR] " + ex.getMessage());
            } catch (Exception ex) {
                System.out.println("\n[UNEXPECTED ERROR] " + ex.getMessage());
            }
        }
    }

    private void printMenu() {
        System.out.println("\n============================================================");
        System.out.println("       SWYNEX Order & Customer Management (PostgreSQL)");
        System.out.println("============================================================");
        System.out.println("  Customers:");
        System.out.println("    1. Create Customer");
        System.out.println("    2. List All Customers");
        System.out.println("    3. Find Customer (by ID or Name/Email)");
        System.out.println("    4. Update Customer");
        System.out.println("    5. Delete Customer");
        System.out.println("  Orders:");
        System.out.println("    6. Create Order");
        System.out.println("    7. List All Orders");
        System.out.println("    8. Find Order by ID / Filter by Status");
        System.out.println("    9. Update Order (Details or Status)");
        System.out.println("   10. Delete Order");
        System.out.println("    0. Exit");
        System.out.println("------------------------------------------------------------");
    }

    private void handleCreateCustomer() {
        System.out.println("\n--- Create Customer ---");
        String name = prompt("Full name: ");
        String email = prompt("Email: ");
        String phone = prompt("Phone: ");

        Customer created = service.createCustomer(name, email, phone);
        System.out.println("[SUCCESS] Created customer with ID: " + created.getId());
        printCustomersTable(List.of(created));
    }

    private void handleListCustomers() {
        System.out.println("\n--- All Customers ---");
        List<Customer> customers = service.listCustomers();
        printCustomersTable(customers);
    }

    private void handleSearchCustomers() {
        System.out.println("\n--- Find Customer ---");
        String mode = prompt("Search by (1) ID or (2) Name/Email keyword [1/2]: ").trim();
        if ("1".equals(mode)) {
            int id = InputValidator.parsePositiveInt(prompt("Customer ID: "), "Customer ID");
            Customer customer = service.getCustomerById(id);
            printCustomersTable(List.of(customer));
        } else if ("2".equals(mode)) {
            String keyword = prompt("Keyword: ");
            List<Customer> results = service.searchCustomers(keyword);
            printCustomersTable(results);
        } else {
            throw new ValidationException("Please enter 1 or 2.");
        }
    }

    private void handleUpdateCustomer() {
        System.out.println("\n--- Update Customer ---");
        int id = InputValidator.parsePositiveInt(prompt("Customer ID to update: "), "Customer ID");
        Customer existing = service.getCustomerById(id);
        System.out.println("Current -> Name: " + existing.getFullName()
                + " | Email: " + existing.getEmail()
                + " | Phone: " + existing.getPhone());
        System.out.println("(Press Enter to keep the current value)");

        String nameInput = prompt("New full name: ");
        String emailInput = prompt("New email: ");
        String phoneInput = prompt("New phone: ");

        String finalName = nameInput.isBlank() ? existing.getFullName() : nameInput;
        String finalEmail = emailInput.isBlank() ? existing.getEmail() : emailInput;
        String finalPhone = phoneInput.isBlank() ? existing.getPhone() : phoneInput;

        Customer updated = service.updateCustomer(id, finalName, finalEmail, finalPhone);
        System.out.println("[SUCCESS] Customer #" + id + " updated.");
        printCustomersTable(List.of(updated));
    }

    private void handleDeleteCustomer() {
        System.out.println("\n--- Delete Customer ---");
        int id = InputValidator.parsePositiveInt(prompt("Customer ID to delete: "), "Customer ID");
        Customer existing = service.getCustomerById(id);
        printCustomersTable(List.of(existing));

        String confirm = prompt("Are you sure you want to delete this customer? (yes/no): ").trim();
        if (!"yes".equalsIgnoreCase(confirm) && !"y".equalsIgnoreCase(confirm)) {
            System.out.println("Delete cancelled.");
            return;
        }
        service.deleteCustomer(id);
        System.out.println("[SUCCESS] Customer #" + id + " deleted.");
    }

    private void handleCreateOrder() {
        System.out.println("\n--- Create Order ---");
        int customerId = InputValidator.parsePositiveInt(prompt("Customer ID: "), "Customer ID");
        String product = prompt("Product name: ");
        int quantity = InputValidator.parsePositiveInt(prompt("Quantity: "), "Quantity");
        BigDecimal unitPrice = InputValidator.parsePositiveAmount(prompt("Unit price: "), "Unit price");
        String rawStatus = prompt("Status [" + OrderStatus.allowedValues() + "] (default PENDING): ");
        OrderStatus status = rawStatus.isBlank()
                ? OrderStatus.PENDING
                : InputValidator.parseOrderStatus(rawStatus);
        String notes = prompt("Notes (optional): ");

        Order created = service.createOrder(customerId, product, quantity, unitPrice, status, notes);
        System.out.println("[SUCCESS] Created order with ID: " + created.getId());
        printOrdersTable(List.of(created));
    }

    private void handleListOrders() {
        System.out.println("\n--- All Orders ---");
        List<Order> orders = service.listOrders();
        printOrdersTable(orders);
    }

    private void handleFindOrFilterOrders() {
        System.out.println("\n--- Find / Filter Orders ---");
        String mode = prompt("Filter by (1) Order ID, (2) Status, or (3) Customer ID [1/2/3]: ").trim();
        switch (mode) {
            case "1" -> {
                int id = InputValidator.parsePositiveInt(prompt("Order ID: "), "Order ID");
                Order order = service.getOrderById(id);
                printOrdersTable(List.of(order));
            }
            case "2" -> {
                OrderStatus status = InputValidator.parseOrderStatus(
                        prompt("Status (" + OrderStatus.allowedValues() + "): "));
                printOrdersTable(service.listOrdersByStatus(status));
            }
            case "3" -> {
                int customerId = InputValidator.parsePositiveInt(prompt("Customer ID: "), "Customer ID");
                printOrdersTable(service.listOrdersByCustomer(customerId));
            }
            default -> throw new ValidationException("Please enter 1, 2, or 3.");
        }
    }

    private void handleUpdateOrder() {
        System.out.println("\n--- Update Order ---");
        int id = InputValidator.parsePositiveInt(prompt("Order ID to update: "), "Order ID");
        Order existing = service.getOrderById(id);
        printOrdersTable(List.of(existing));

        String mode = prompt("Update (1) Status only or (2) Full order details [1/2]: ").trim();
        if ("1".equals(mode)) {
            OrderStatus status = InputValidator.parseOrderStatus(
                    prompt("New status (" + OrderStatus.allowedValues() + "): "));
            Order updated = service.updateOrderStatus(id, status);
            System.out.println("[SUCCESS] Order #" + id + " status updated to " + updated.getStatus() + ".");
            printOrdersTable(List.of(updated));
        } else if ("2".equals(mode)) {
            System.out.println("(Press Enter to keep the current value)");
            String custRaw = prompt("Customer ID [" + existing.getCustomerId() + "]: ");
            String prodRaw = prompt("Product name [" + existing.getProductName() + "]: ");
            String qtyRaw = prompt("Quantity [" + existing.getQuantity() + "]: ");
            String priceRaw = prompt("Unit price [" + existing.getUnitPrice() + "]: ");
            String statusRaw = prompt("Status [" + existing.getStatus() + "]: ");
            String notesRaw = prompt("Notes [" + (existing.getNotes() == null ? "" : existing.getNotes()) + "]: ");

            int customerId = custRaw.isBlank()
                    ? existing.getCustomerId()
                    : InputValidator.parsePositiveInt(custRaw, "Customer ID");
            String product = prodRaw.isBlank() ? existing.getProductName() : prodRaw;
            int quantity = qtyRaw.isBlank()
                    ? existing.getQuantity()
                    : InputValidator.parsePositiveInt(qtyRaw, "Quantity");
            BigDecimal unitPrice = priceRaw.isBlank()
                    ? existing.getUnitPrice()
                    : InputValidator.parsePositiveAmount(priceRaw, "Unit price");
            OrderStatus status = statusRaw.isBlank()
                    ? existing.getStatus()
                    : InputValidator.parseOrderStatus(statusRaw);
            String notes = notesRaw.isBlank() ? existing.getNotes() : notesRaw;

            Order updated = service.updateOrder(id, customerId, product, quantity, unitPrice, status, notes);
            System.out.println("[SUCCESS] Order #" + id + " updated.");
            printOrdersTable(List.of(updated));
        } else {
            throw new ValidationException("Please enter 1 or 2.");
        }
    }

    private void handleDeleteOrder() {
        System.out.println("\n--- Delete Order ---");
        int id = InputValidator.parsePositiveInt(prompt("Order ID to delete: "), "Order ID");
        Order existing = service.getOrderById(id);
        printOrdersTable(List.of(existing));

        String confirm = prompt("Are you sure you want to delete this order? (yes/no): ").trim();
        if (!"yes".equalsIgnoreCase(confirm) && !"y".equalsIgnoreCase(confirm)) {
            System.out.println("Delete cancelled.");
            return;
        }
        service.deleteOrder(id);
        System.out.println("[SUCCESS] Order #" + id + " deleted.");
    }

    private String prompt(String label) {
        System.out.print(label);
        if (!scanner.hasNextLine()) {
            return "";
        }
        return scanner.nextLine();
    }

    private static void printCustomersTable(List<Customer> customers) {
        if (customers.isEmpty()) {
            System.out.println("(No customers found.)");
            return;
        }
        String fmt = "| %-4s | %-22s | %-28s | %-16s | %-16s |%n";
        String line = "+------+------------------------+------------------------------+------------------+------------------+";
        System.out.println(line);
        System.out.printf(fmt, "ID", "Full Name", "Email", "Phone", "Created");
        System.out.println(line);
        for (Customer c : customers) {
            String created = c.getCreatedAt() == null ? "-" : TS_FORMAT.format(c.getCreatedAt());
            System.out.printf(fmt,
                    c.getId(),
                    truncate(c.getFullName(), 22),
                    truncate(c.getEmail(), 28),
                    truncate(c.getPhone(), 16),
                    created);
        }
        System.out.println(line);
    }

    private static void printOrdersTable(List<Order> orders) {
        if (orders.isEmpty()) {
            System.out.println("(No orders found.)");
            return;
        }
        String fmt = "| %-4s | %-18s | %-24s | %-4s | %-10s | %-11s | %-10s |%n";
        String line = "+------+--------------------+--------------------------+------+------------+-------------+------------+";
        System.out.println(line);
        System.out.printf(fmt, "ID", "Customer", "Product", "Qty", "UnitPrice", "Total", "Status");
        System.out.println(line);
        for (Order o : orders) {
            String custLabel = o.getCustomerName() != null
                    ? o.getCustomerName()
                    : ("#" + o.getCustomerId());
            System.out.printf(fmt,
                    o.getId(),
                    truncate(custLabel, 18),
                    truncate(o.getProductName(), 24),
                    o.getQuantity(),
                    o.getUnitPrice(),
                    o.getTotalAmount(),
                    o.getStatus().name());
        }
        System.out.println(line);
    }

    private static String truncate(String s, int maxLen) {
        if (s == null) {
            return "";
        }
        if (s.length() <= maxLen) {
            return s;
        }
        return s.substring(0, maxLen - 3) + "...";
    }
}
