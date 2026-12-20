package com.swynex.banking.util;

import java.io.Console;
import java.util.NoSuchElementException;
import java.util.Scanner;

/**
 * Safe console input reader that prevents crashes on non-numeric or unexpected input.
 */
public class ConsoleInput {
    private final Scanner scanner;

    public ConsoleInput(Scanner scanner) {
        this.scanner = scanner;
    }

    public String readLine(String prompt) {
        System.out.print(prompt);
        try {
            if (!scanner.hasNextLine()) {
                throw new InputEndException("Input stream closed.");
            }
            return scanner.nextLine().trim();
        } catch (NoSuchElementException ex) {
            throw new InputEndException("Input stream ended.", ex);
        }
    }

    public String readRawLine(String prompt) {
        System.out.print(prompt);
        try {
            if (!scanner.hasNextLine()) {
                throw new InputEndException("Input stream closed.");
            }
            return scanner.nextLine();
        } catch (NoSuchElementException ex) {
            throw new InputEndException("Input stream ended.", ex);
        }
    }

    public String readPassword(String prompt) {
        Console console = System.console();
        if (console != null) {
            char[] chars = console.readPassword("%s", prompt);
            if (chars == null) {
                throw new InputEndException("Input stream closed.");
            }
            String value = new String(chars);
            java.util.Arrays.fill(chars, '\0');
            return value;
        }
        return readRawLine(prompt);
    }

    public int readInt(String prompt) {
        while (true) {
            String raw = readLine(prompt);
            try {
                return Integer.parseInt(raw);
            } catch (NumberFormatException ex) {
                ConsolePrinter.printError("Invalid whole number. Please enter digits only.");
            }
        }
    }

    public double readDouble(String prompt) {
        while (true) {
            String raw = readLine(prompt);
            try {
                double value = Double.parseDouble(raw);
                if (!Double.isFinite(value)) {
                    ConsolePrinter.printError("Invalid numeric value. Please try again.");
                    continue;
                }
                return value;
            } catch (NumberFormatException ex) {
                ConsolePrinter.printError("Invalid amount. Please enter a valid numeric value.");
            }
        }
    }

    public boolean readConfirmation(String prompt) {
        String response = readLine(prompt + " (Y/N): ");
        return response.equalsIgnoreCase("Y") || response.equalsIgnoreCase("YES");
    }

    /**
     * Unchecked signal used when standard input reaches EOF cleanly.
     */
    public static class InputEndException extends RuntimeException {
        private static final long serialVersionUID = 1L;

        public InputEndException(String message) {
            super(message);
        }

        public InputEndException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
