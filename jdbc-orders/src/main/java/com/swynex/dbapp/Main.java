package com.swynex.dbapp;

import com.swynex.dbapp.config.DatabaseConfig;
import com.swynex.dbapp.config.DatabaseConnectionManager;
import com.swynex.dbapp.dao.CustomerDao;
import com.swynex.dbapp.dao.OrderDao;
import com.swynex.dbapp.exception.DatabaseException;
import com.swynex.dbapp.service.OrderManagementService;
import com.swynex.dbapp.ui.ConsoleMenu;

import java.util.Scanner;

/**
 * Application entry point for the SWYNEX Java JDBC Database Application.
 */
public class Main {

    public static void main(String[] args) {
        try {
            DatabaseConfig config = DatabaseConfig.load();
            DatabaseConnectionManager connectionManager = new DatabaseConnectionManager(config);
            connectionManager.verifyConnectionAndSchema();

            if (args.length > 0 && "--check".equalsIgnoreCase(args[0])) {
                System.out.println("[OK] Connected to PostgreSQL and verified schema ('customers', 'orders').");
                return;
            }

            CustomerDao customerDao = new CustomerDao(connectionManager);
            OrderDao orderDao = new OrderDao(connectionManager);
            OrderManagementService service = new OrderManagementService(customerDao, orderDao);

            try (Scanner scanner = new Scanner(System.in)) {
                ConsoleMenu menu = new ConsoleMenu(service, scanner);
                menu.run();
            }
        } catch (IllegalStateException | DatabaseException ex) {
            System.err.println("[STARTUP ERROR] " + ex.getMessage());
            System.exit(1);
        } catch (Exception ex) {
            System.err.println("[FATAL ERROR] Unexpected startup failure: " + ex.getMessage());
            System.exit(1);
        }
    }
}
