package com.swynex.dbapp.service;

import com.swynex.dbapp.dao.CustomerDao;
import com.swynex.dbapp.dao.OrderDao;
import com.swynex.dbapp.exception.ValidationException;
import com.swynex.dbapp.model.Customer;
import com.swynex.dbapp.model.Order;
import com.swynex.dbapp.model.OrderStatus;
import com.swynex.dbapp.util.InputValidator;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Application service layer coordinating input validation and relational
 * consistency checks before delegating to {@link CustomerDao} and {@link OrderDao}.
 */
public class OrderManagementService {

    private final CustomerDao customerDao;
    private final OrderDao orderDao;

    public OrderManagementService(CustomerDao customerDao, OrderDao orderDao) {
        this.customerDao = customerDao;
        this.orderDao = orderDao;
    }

    // ---- Customer Operations ----

    public Customer createCustomer(String fullName, String email, String phone) {
        String validName = InputValidator.requireNonBlank(fullName, "Full name", 120);
        String validEmail = InputValidator.validateEmail(email);
        String validPhone = InputValidator.validatePhone(phone);

        return customerDao.create(new Customer(validName, validEmail, validPhone));
    }

    public Customer getCustomerById(int id) {
        InputValidator.requirePositiveInt(id, "Customer ID");
        return customerDao.findById(id)
                .orElseThrow(() -> new ValidationException("Customer with ID " + id + " was not found."));
    }

    public List<Customer> listCustomers() {
        return customerDao.findAll();
    }

    public List<Customer> searchCustomers(String keyword) {
        String validKeyword = InputValidator.requireNonBlank(keyword, "Search keyword", 120);
        return customerDao.search(validKeyword);
    }

    public Customer updateCustomer(int id, String fullName, String email, String phone) {
        InputValidator.requirePositiveInt(id, "Customer ID");
        String validName = InputValidator.requireNonBlank(fullName, "Full name", 120);
        String validEmail = InputValidator.validateEmail(email);
        String validPhone = InputValidator.validatePhone(phone);

        Customer existing = getCustomerById(id);
        existing.setFullName(validName);
        existing.setEmail(validEmail);
        existing.setPhone(validPhone);

        if (!customerDao.update(existing)) {
            throw new ValidationException("Customer with ID " + id + " was not found.");
        }
        return getCustomerById(id);
    }

    public void deleteCustomer(int id) {
        InputValidator.requirePositiveInt(id, "Customer ID");
        getCustomerById(id);
        if (!customerDao.deleteById(id)) {
            throw new ValidationException("Customer with ID " + id + " was not found.");
        }
    }

    // ---- Order Operations ----

    public Order createOrder(int customerId, String productName, int quantity,
                             BigDecimal unitPrice, OrderStatus status, String notes) {
        InputValidator.requirePositiveInt(customerId, "Customer ID");
        getCustomerById(customerId);

        String validProduct = InputValidator.requireNonBlank(productName, "Product name", 150);
        int validQty = InputValidator.requirePositiveInt(quantity, "Quantity");
        BigDecimal validPrice = InputValidator.requirePositiveAmount(unitPrice, "Unit price");
        OrderStatus validStatus = (status == null) ? OrderStatus.PENDING : status;
        String validNotes = InputValidator.optionalText(notes, "Notes", 500);

        BigDecimal total = calculateTotal(validPrice, validQty);

        Order order = new Order();
        order.setCustomerId(customerId);
        order.setProductName(validProduct);
        order.setQuantity(validQty);
        order.setUnitPrice(validPrice);
        order.setTotalAmount(total);
        order.setStatus(validStatus);
        order.setNotes(validNotes);

        return orderDao.create(order);
    }

    public Order getOrderById(int id) {
        InputValidator.requirePositiveInt(id, "Order ID");
        return orderDao.findById(id)
                .orElseThrow(() -> new ValidationException("Order with ID " + id + " was not found."));
    }

    public List<Order> listOrders() {
        return orderDao.findAll();
    }

    public List<Order> listOrdersByStatus(OrderStatus status) {
        if (status == null) {
            throw new ValidationException("Order status cannot be null.");
        }
        return orderDao.findByStatus(status);
    }

    public List<Order> listOrdersByCustomer(int customerId) {
        InputValidator.requirePositiveInt(customerId, "Customer ID");
        getCustomerById(customerId);
        return orderDao.findByCustomerId(customerId);
    }

    public Order updateOrder(int orderId, int customerId, String productName, int quantity,
                             BigDecimal unitPrice, OrderStatus status, String notes) {
        InputValidator.requirePositiveInt(orderId, "Order ID");
        InputValidator.requirePositiveInt(customerId, "Customer ID");

        Order existing = getOrderById(orderId);
        getCustomerById(customerId);

        String validProduct = InputValidator.requireNonBlank(productName, "Product name", 150);
        int validQty = InputValidator.requirePositiveInt(quantity, "Quantity");
        BigDecimal validPrice = InputValidator.requirePositiveAmount(unitPrice, "Unit price");
        if (status == null) {
            throw new ValidationException("Order status cannot be empty. Allowed values: " + OrderStatus.allowedValues());
        }
        String validNotes = InputValidator.optionalText(notes, "Notes", 500);

        existing.setCustomerId(customerId);
        existing.setProductName(validProduct);
        existing.setQuantity(validQty);
        existing.setUnitPrice(validPrice);
        existing.setTotalAmount(calculateTotal(validPrice, validQty));
        existing.setStatus(status);
        existing.setNotes(validNotes);

        if (!orderDao.update(existing)) {
            throw new ValidationException("Order with ID " + orderId + " was not found.");
        }
        return getOrderById(orderId);
    }

    public Order updateOrderStatus(int orderId, OrderStatus status) {
        InputValidator.requirePositiveInt(orderId, "Order ID");
        if (status == null) {
            throw new ValidationException("Order status cannot be empty. Allowed values: " + OrderStatus.allowedValues());
        }
        getOrderById(orderId);
        if (!orderDao.updateStatus(orderId, status)) {
            throw new ValidationException("Order with ID " + orderId + " was not found.");
        }
        return getOrderById(orderId);
    }

    public void deleteOrder(int id) {
        InputValidator.requirePositiveInt(id, "Order ID");
        getOrderById(id);
        if (!orderDao.deleteById(id)) {
            throw new ValidationException("Order with ID " + id + " was not found.");
        }
    }

    public static BigDecimal calculateTotal(BigDecimal unitPrice, int quantity) {
        return unitPrice.multiply(BigDecimal.valueOf(quantity)).setScale(2, RoundingMode.HALF_UP);
    }
}
