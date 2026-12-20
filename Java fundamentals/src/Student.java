import java.util.regex.Pattern;

/**
 * Represents a student entity in the SWYNEX Student Management System.
 * Demonstrates encapsulation, constructor validation, getters/setters, and formatting.
 */
public class Student {

    public static final int MIN_AGE = 16;
    public static final int MAX_AGE = 100;
    public static final double MIN_CGPA = 0.0;
    public static final double MAX_CGPA = 10.0;

    // Standard email format check (local-part@domain.tld)
    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    // ID is final so a student's unique identifier remains unchanged after creation
    private final int id;
    private String name;
    private int age;
    private String department;
    private String email;
    private double cgpa;

    /**
     * Constructs a validated Student object.
     *
     * @param id         unique positive student ID
     * @param name       non-empty student name
     * @param age        student age (16 to 100)
     * @param department non-empty department name
     * @param email      valid email address
     * @param cgpa       student CGPA (0.0 to 10.0)
     * @throws IllegalArgumentException if any field fails validation
     */
    public Student(int id, String name, int age, String department, String email, double cgpa) {
        this.id = validateId(id);
        setName(name);
        setAge(age);
        setDepartment(department);
        setEmail(email);
        setCgpa(cgpa);
    }

    public static int validateId(int id) {
        if (id <= 0) {
            throw new IllegalArgumentException("Student ID must be a positive integer.");
        }
        return id;
    }

    public static String validateName(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Student name must not be empty.");
        }
        return name.trim();
    }

    public static int validateAge(int age) {
        if (age < MIN_AGE || age > MAX_AGE) {
            throw new IllegalArgumentException(
                    "Age must be between " + MIN_AGE + " and " + MAX_AGE + ".");
        }
        return age;
    }

    public static String validateDepartment(String department) {
        if (department == null || department.trim().isEmpty()) {
            throw new IllegalArgumentException("Department must not be empty.");
        }
        return department.trim();
    }

    public static String validateEmail(String email) {
        if (email == null || !EMAIL_PATTERN.matcher(email.trim()).matches()) {
            throw new IllegalArgumentException(
                    "Invalid email format. Please enter a valid email (e.g., name@example.com).");
        }
        return email.trim();
    }

    public static double validateCgpa(double cgpa) {
        if (Double.isNaN(cgpa) || Double.isInfinite(cgpa) || cgpa < MIN_CGPA || cgpa > MAX_CGPA) {
            throw new IllegalArgumentException(
                    "CGPA must be between " + MIN_CGPA + " and " + MAX_CGPA + ".");
        }
        return cgpa;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = validateName(name);
    }

    public int getAge() {
        return age;
    }

    public void setAge(int age) {
        this.age = validateAge(age);
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = validateDepartment(department);
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = validateEmail(email);
    }

    public double getCgpa() {
        return cgpa;
    }

    public void setCgpa(double cgpa) {
        this.cgpa = validateCgpa(cgpa);
    }

    /**
     * Prints a formatted detailed view of this student to the console.
     */
    public void displayStudent() {
        System.out.println("--------------------------------------------------");
        System.out.printf("Student ID  : %d%n", id);
        System.out.printf("Name        : %s%n", name);
        System.out.printf("Age         : %d%n", age);
        System.out.printf("Department  : %s%n", department);
        System.out.printf("Email       : %s%n", email);
        System.out.printf("CGPA        : %.2f%n", cgpa);
        System.out.println("--------------------------------------------------");
    }

    @Override
    public String toString() {
        return String.format(
                "Student{id=%d, name='%s', age=%d, department='%s', email='%s', cgpa=%.2f}",
                id, name, age, department, email, cgpa);
    }
}
