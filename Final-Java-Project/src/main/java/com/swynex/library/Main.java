package com.swynex.library;

import com.swynex.library.config.DatabaseConfig;
import com.swynex.library.exception.DatabaseException;
import com.swynex.library.service.LibraryService;
import com.swynex.library.ui.ConsoleMenu;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Scanner;

/**
 * Application entry point for the SWYNEX Smart Campus &amp; Library Resource Management System.
 */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        try {
            DatabaseConfig dbConfig = DatabaseConfig.load();
            try (Connection conn = dbConfig.getConnection()) {
                if (!conn.isValid(5)) {
                    System.err.println("[DATABASE ERROR] PostgreSQL connection validation timed out.");
                    System.exit(1);
                }
            } catch (SQLException ex) {
                System.err.println("[DATABASE ERROR] Failed during startup connection verification: " + ex.getMessage());
                System.exit(1);
            }

            LibraryService libraryService = new LibraryService(dbConfig);
            try (Scanner scanner = new Scanner(System.in)) {
                ConsoleMenu menu = new ConsoleMenu(libraryService, scanner);
                menu.start();
            }
        } catch (DatabaseException ex) {
            System.err.println(ex.getMessage());
            System.err.println("Hint: Configure DB_URL, DB_USER, and DB_PASSWORD via environment variables or .env.");
            System.exit(1);
        }
    }
}
