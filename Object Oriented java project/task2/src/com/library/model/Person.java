package com.library.model;

/**
 * Abstraction & Encapsulation & Inheritance:
 * Abstract base class representing a person interacting with the library system.
 */
public abstract class Person {

    // Encapsulation: private fields accessible only via validated getters/setters
    private final int id;
    private String name;
    private String email;

    protected Person(int id, String name, String email) {
        if (id <= 0) {
            throw new IllegalArgumentException("Person ID must be positive.");
        }
        this.id = id;
        setName(name);
        setEmail(email);
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Name cannot be null or blank.");
        }
        this.name = name.trim();
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        if (email == null || !email.contains("@") || email.isBlank()) {
            throw new IllegalArgumentException("Valid email address is required.");
        }
        this.email = email.trim();
    }

    // Abstraction: Subclasses define their role description
    public abstract String getRoleDescription();

    @Override
    public String toString() {
        return String.format("%s (ID: %d, Email: %s) - %s", name, id, email, getRoleDescription());
    }
}
