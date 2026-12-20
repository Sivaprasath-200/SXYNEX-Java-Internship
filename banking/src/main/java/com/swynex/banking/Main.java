package com.swynex.banking;

import com.swynex.banking.menu.MainMenu;
import com.swynex.banking.service.AccountService;
import com.swynex.banking.service.AuthenticationService;
import com.swynex.banking.service.BankingService;
import com.swynex.banking.util.ConsoleInput;

import java.util.Scanner;

/**
 * Entry point for the SWYNEX Banking Management System console application.
 */
public class Main {
    public static void main(String[] args) {
        BankingService bankingService = new BankingService();
        AccountService accountService = new AccountService(bankingService);
        AuthenticationService authService = new AuthenticationService(bankingService);

        try (Scanner scanner = new Scanner(System.in)) {
            ConsoleInput input = new ConsoleInput(scanner);
            MainMenu mainMenu = new MainMenu(accountService, authService, input);
            mainMenu.start();
        }
    }
}
