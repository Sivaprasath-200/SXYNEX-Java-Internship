import java.util.ArrayList;
import java.util.Comparator;
import java.util.InputMismatchException;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Scanner;
import java.util.TreeMap;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Manages student records in memory using an ArrayList and provides
 * CRUD operations, sorting, and statistical reporting.
 */
public class StudentManager {

    private static final String SEPARATOR = "==================================================";
    private static final String SUB_SEPARATOR = "--------------------------------------------------";

    private final ArrayList<Student> students = new ArrayList<>();
    private final Scanner scanner;

    /**
     * Creates a StudentManager using a shared Scanner instance for console input.
     *
     * @param scanner the Scanner connected to standard input
     */
    public StudentManager(Scanner scanner) {
        if (scanner == null) {
            throw new IllegalArgumentException("Scanner must not be null.");
        }
        this.scanner = scanner;
    }

    /**
     * Prompts the user for student details, validates them, prevents duplicate IDs,
     * and adds the new Student to the ArrayList.
     */
    public void addStudent() {
        System.out.println();
        System.out.println(SEPARATOR);
        System.out.println("                ADD NEW STUDENT");
        System.out.println(SEPARATOR);

        int id = readValidated("Enter Student ID: ", raw -> Student.validateId(parseIntStrict(raw)));
        try {
            if (findStudentById(id) != null) {
                throw new IllegalArgumentException(
                        "Student with ID " + id + " already exists. Duplicate IDs are not allowed.");
            }
        } catch (IllegalArgumentException e) {
            System.out.println("[ERROR] " + e.getMessage());
            return;
        }

        String name = readValidated("Enter Student Name: ", Student::validateName);
        int age = readValidated(
                "Enter Age (" + Student.MIN_AGE + "-" + Student.MAX_AGE + "): ",
                raw -> Student.validateAge(parseIntStrict(raw)));
        String department = readValidated("Enter Department: ", Student::validateDepartment);
        String email = readValidated("Enter Email: ", Student::validateEmail);
        double cgpa = readValidated(
                "Enter CGPA (" + Student.MIN_CGPA + "-" + Student.MAX_CGPA + "): ",
                raw -> Student.validateCgpa(parseDoubleStrict(raw)));

        try {
            Student student = new Student(id, name, age, department, email, cgpa);
            students.add(student);
            System.out.println("\n[SUCCESS] Student added successfully!");
            student.displayStudent();
        } catch (IllegalArgumentException e) {
            System.out.println("[ERROR] Failed to add student: " + e.getMessage());
        }
    }

    /**
     * Displays all registered students in a formatted table.
     */
    public void viewAllStudents() {
        System.out.println();
        if (students.isEmpty()) {
            System.out.println("No students found.");
            return;
        }

        int nameWidth = Math.max(10, maxFieldLength(Field.NAME) + 2);
        int deptWidth = Math.max(12, maxFieldLength(Field.DEPARTMENT) + 2);
        int emailWidth = Math.max(20, maxFieldLength(Field.EMAIL) + 2);

        String rowFormat = "%-8s %-" + nameWidth + "s %-6s %-" + deptWidth + "s %-" + emailWidth + "s %-6s%n";
        int totalWidth = 8 + 1 + nameWidth + 1 + 6 + 1 + deptWidth + 1 + emailWidth + 1 + 6;
        String border = "=".repeat(totalWidth);
        String divider = "-".repeat(totalWidth);

        System.out.println(border);
        System.out.println("                         STUDENT RECORDS");
        System.out.println(border);
        System.out.printf(rowFormat, "ID", "NAME", "AGE", "DEPARTMENT", "EMAIL", "CGPA");
        System.out.println(divider);

        for (Student student : students) {
            System.out.printf(
                    rowFormat,
                    student.getId(),
                    student.getName(),
                    student.getAge(),
                    student.getDepartment(),
                    student.getEmail(),
                    String.format("%.2f", student.getCgpa()));
        }
        System.out.println(border);
        System.out.println("Total Students: " + students.size());
    }

    /**
     * Prompts for a student ID and displays matching student details if found.
     */
    public void searchStudentById() {
        System.out.println();
        System.out.println(SEPARATOR);
        System.out.println("                 SEARCH STUDENT");
        System.out.println(SEPARATOR);

        if (students.isEmpty()) {
            System.out.println("No students found.");
            return;
        }

        int id = readValidated("Enter Student ID to search: ", raw -> Student.validateId(parseIntStrict(raw)));
        Student student = findStudentById(id);

        if (student == null) {
            System.out.println("[INFO] Student not found with ID: " + id);
        } else {
            System.out.println("\n[SUCCESS] Student found:");
            student.displayStudent();
        }
    }

    /**
     * Updates mutable details (name, age, department, email, CGPA) for an existing student
     * while keeping the original student ID unchanged.
     */
    public void updateStudent() {
        System.out.println();
        System.out.println(SEPARATOR);
        System.out.println("             UPDATE STUDENT DETAILS");
        System.out.println(SEPARATOR);

        if (students.isEmpty()) {
            System.out.println("No students found.");
            return;
        }

        int id = readValidated("Enter Student ID to update: ", raw -> Student.validateId(parseIntStrict(raw)));
        Student student = findStudentById(id);

        if (student == null) {
            System.out.println("[INFO] Student not found with ID: " + id);
            return;
        }

        System.out.println("\nCurrent Student Details:");
        student.displayStudent();
        System.out.println("Enter new values (press Enter without typing to keep the current value).");

        promptOptionalUpdate("Name", student.getName(), student::setName);
        promptOptionalUpdate("Age", String.valueOf(student.getAge()),
                raw -> student.setAge(parseIntStrict(raw)));
        promptOptionalUpdate("Department", student.getDepartment(), student::setDepartment);
        promptOptionalUpdate("Email", student.getEmail(), student::setEmail);
        promptOptionalUpdate("CGPA", String.format("%.2f", student.getCgpa()),
                raw -> student.setCgpa(parseDoubleStrict(raw)));

        System.out.println("\n[SUCCESS] Student details updated successfully!");
        student.displayStudent();
    }

    /**
     * Deletes a student record after asking the user for confirmation.
     */
    public void deleteStudent() {
        System.out.println();
        System.out.println(SEPARATOR);
        System.out.println("                 DELETE STUDENT");
        System.out.println(SEPARATOR);

        if (students.isEmpty()) {
            System.out.println("No students found.");
            return;
        }

        int id = readValidated("Enter Student ID to delete: ", raw -> Student.validateId(parseIntStrict(raw)));
        Student student = findStudentById(id);

        if (student == null) {
            System.out.println("[INFO] Student not found with ID: " + id);
            return;
        }

        System.out.println("\nStudent to be deleted:");
        student.displayStudent();

        String confirmation = readLine("Are you sure you want to delete this student? (Y/N): ");
        if (confirmation.equalsIgnoreCase("Y") || confirmation.equalsIgnoreCase("YES")) {
            students.remove(student);
            System.out.println("[SUCCESS] Student with ID " + id + " deleted successfully.");
        } else {
            System.out.println("[INFO] Deletion cancelled.");
        }
    }

    /**
     * Sorts student records alphabetically by name (case-insensitive) and displays the result.
     */
    public void sortStudentsByName() {
        System.out.println();
        if (students.isEmpty()) {
            System.out.println("No students found.");
            return;
        }

        students.sort(
                Comparator.comparing(Student::getName, String.CASE_INSENSITIVE_ORDER)
                        .thenComparingInt(Student::getId));

        System.out.println("[SUCCESS] Students sorted alphabetically by name.");
        viewAllStudents();
    }

    /**
     * Displays summary statistics: total count, average/highest/lowest CGPA,
     * and student count per department.
     */
    public void displayStatistics() {
        System.out.println();
        System.out.println(SEPARATOR);
        System.out.println("               STUDENT STATISTICS");
        System.out.println(SEPARATOR);

        if (students.isEmpty()) {
            System.out.println("No students found.");
            System.out.println(SEPARATOR);
            return;
        }

        double totalCgpa = 0.0;
        double highestCgpa = students.get(0).getCgpa();
        double lowestCgpa = students.get(0).getCgpa();
        Student topStudent = students.get(0);
        Student lowestStudent = students.get(0);

        Map<String, Integer> departmentCounts = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);

        for (Student student : students) {
            double cgpa = student.getCgpa();
            totalCgpa += cgpa;

            if (cgpa > highestCgpa) {
                highestCgpa = cgpa;
                topStudent = student;
            }
            if (cgpa < lowestCgpa) {
                lowestCgpa = cgpa;
                lowestStudent = student;
            }

            String dept = student.getDepartment();
            departmentCounts.put(dept, departmentCounts.getOrDefault(dept, 0) + 1);
        }

        double averageCgpa = totalCgpa / students.size();

        System.out.printf("Total Students  : %d%n", students.size());
        System.out.printf("Average CGPA    : %.2f%n", averageCgpa);
        System.out.printf("Highest CGPA    : %.2f (%s, ID: %d)%n",
                highestCgpa, topStudent.getName(), topStudent.getId());
        System.out.printf("Lowest CGPA     : %.2f (%s, ID: %d)%n",
                lowestCgpa, lowestStudent.getName(), lowestStudent.getId());
        System.out.println(SUB_SEPARATOR);
        System.out.println("Students by Department:");

        for (Map.Entry<String, Integer> entry : departmentCounts.entrySet()) {
            System.out.printf("  - %-20s : %d%n", entry.getKey(), entry.getValue());
        }
        System.out.println(SEPARATOR);
    }

    /**
     * Searches the student list using a loop and returns the matching Student or null.
     *
     * @param id the student ID to search for
     * @return matching Student object, or null if not found
     */
    public Student findStudentById(int id) {
        for (Student student : students) {
            if (student.getId() == id) {
                return student;
            }
        }
        return null;
    }

    /**
     * Reads an integer from the console safely using nextLine() and strict parsing.
     *
     * @param prompt message shown before reading input
     * @return parsed integer value
     * @throws InputMismatchException if the input is not a valid integer
     */
    public int readIntInput(String prompt) {
        return parseIntStrict(readLine(prompt));
    }

    private int parseIntStrict(String raw) {
        if (raw.isEmpty()) {
            throw new InputMismatchException("Input cannot be empty. Please enter a valid integer.");
        }
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException e) {
            throw new InputMismatchException("Invalid integer input: '" + raw + "'.");
        }
    }

    private double parseDoubleStrict(String raw) {
        if (raw.isEmpty()) {
            throw new InputMismatchException("Input cannot be empty. Please enter a valid decimal number.");
        }
        try {
            return Double.parseDouble(raw);
        } catch (NumberFormatException e) {
            throw new InputMismatchException("Invalid decimal input: '" + raw + "'.");
        }
    }

    private String readLine(String prompt) {
        System.out.print(prompt);
        if (!scanner.hasNextLine()) {
            throw new NoSuchElementException("Input stream ended unexpectedly.");
        }
        return scanner.nextLine().trim();
    }

    private <T> T readValidated(String prompt, Function<String, T> parserAndValidator) {
        while (true) {
            try {
                String raw = readLine(prompt);
                return parserAndValidator.apply(raw);
            } catch (InputMismatchException | IllegalArgumentException e) {
                System.out.println("[ERROR] " + e.getMessage());
            }
        }
    }

    private void promptOptionalUpdate(String label, String currentValue, Consumer<String> applyUpdate) {
        while (true) {
            String raw = readLine("Enter new " + label + " [" + currentValue + "]: ");
            if (raw.isEmpty()) {
                return;
            }
            try {
                applyUpdate.accept(raw);
                return;
            } catch (InputMismatchException | IllegalArgumentException e) {
                System.out.println("[ERROR] " + e.getMessage());
            }
        }
    }

    private enum Field {
        NAME, DEPARTMENT, EMAIL
    }

    private int maxFieldLength(Field field) {
        int max = 0;
        for (Student student : students) {
            int len = switch (field) {
                case NAME -> student.getName().length();
                case DEPARTMENT -> student.getDepartment().length();
                case EMAIL -> student.getEmail().length();
            };
            if (len > max) {
                max = len;
            }
        }
        return max;
    }
}
