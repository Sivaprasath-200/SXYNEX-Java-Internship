package com.swynex.library.model;

/**
 * Contract for domain entities that carry a unique identifier and human-readable summary.
 */
public interface Identifiable {

    Long getId();

    String getSummary();
}
