import java.util.InputMismatchException;
import java.util.NoSuchElementException;
import java.util.Scanner;

/**
 * Entry point for the SWYNEX Student Management System console application.
 * Displays the menu and routes user selections to StudentManager.
 */
public class Main {

    private static final int MENU_ADD_STUDENT = 1;
    private static final int MENU_VIEW_ALL = 2;
    private static final int MENU_SEARCH = 3;
    private static final int MENU_UPDATE = 4;
    private static final int MENU_DELETE = 5;
    private static final int MENU_SORT = 6;
    private static final int MENU_STATISTICS = 7;
    private static final int MENU_EXIT = 8;

    public static void main(String[] args) {
        try (Scanner scanner = new Scanner(System.in)) {
            StudentManager manager = new StudentManager(scanner);
            boolean running = true;

            while (running) {
                displayMenu();
                try {
                    int choice = manager.readIntInput("Enter your choice: ");

                    switch (choice) {
                        case MENU_ADD_STUDENT:
                            manager.addStudent();
                            break;
                        case MENU_VIEW_ALL:
                            manager.viewAllStudents();
                            break;
                        case MENU_SEARCH:
                            manager.searchStudentById();
                            break;
                        case MENU_UPDATE:
                            manager.updateStudent();
                            break;
                        case MENU_DELETE:
                            manager.deleteStudent();
                            break;
                        case MENU_SORT:
                            manager.sortStudentsByName();
                            break;
                        case MENU_STATISTICS:
                            manager.displayStatistics();
                            break;
                        case MENU_EXIT:
                            System.out.println("\nThank you for using SWYNEX Student Management System. Goodbye!");
                            running = false;
                            break;
                        default:
                            System.out.println(
                                    "[ERROR] Invalid menu choice (" + choice + "). Please enter a number between 1 and 8.");
                            break;
                    }
                } catch (InputMismatchException e) {
                    System.out.println("[ERROR] " + e.getMessage() + " Please enter a number between 1 and 8.");
                } catch (NoSuchElementException e) {
                    System.out.println("\n[INFO] Input stream closed. Exiting application.");
                    running = false;
                } catch (Exception e) {
                    System.out.println("[ERROR] An unexpected error occurred: " + e.getMessage());
                }
            }
        }
    }

    private static void displayMenu() {
        System.out.println();
        System.out.println("==================================================");
        System.out.println("          SWYNEX STUDENT MANAGEMENT SYSTEM");
        System.out.println("==================================================");
        System.out.println();
        System.out.println("1. Add New Student");
        System.out.println("2. View All Students");
        System.out.println("3. Search Student");
        System.out.println("4. Update Student Details");
        System.out.println("5. Delete Student");
        System.out.println("6. Sort Students by Name");
        System.out.println("7. Display Student Statistics");
        System.out.println("8. Exit");
        System.out.println();
        System.out.println("==================================================");
    }
}
