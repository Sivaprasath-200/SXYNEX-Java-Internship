package com.library.model;

/**
 * Inheritance & Polymorphism:
 * Represents a library staff member who manages catalog operations.
 */
public class Librarian extends Person {

    private String employeeCode;
    private String department;

    public Librarian(int id, String name, String email, String employeeCode, String department) {
        super(id, name, email);
        setEmployeeCode(employeeCode);
        setDepartment(department);
    }

    public String getEmployeeCode() {
        return employeeCode;
    }

    public void setEmployeeCode(String employeeCode) {
        if (employeeCode == null || employeeCode.isBlank()) {
            throw new IllegalArgumentException("Employee code cannot be null or blank.");
        }
        this.employeeCode = employeeCode.trim();
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        if (department == null || department.isBlank()) {
            throw new IllegalArgumentException("Department cannot be null or blank.");
        }
        this.department = department.trim();
    }

    @Override
    public String getRoleDescription() {
        return String.format("Librarian [%s, Dept: %s]", employeeCode, department);
    }
}
