package com.swynex.library.model;

/**
 * Lifecycle state of a borrowing transaction with defensive transition rules.
 */
public enum LoanStatus {
    ACTIVE,
    OVERDUE,
    RETURNED;

    public boolean canTransitionTo(LoanStatus target) {
        if (target == null || target == this) {
            return false;
        }
        return switch (this) {
            case ACTIVE -> target == OVERDUE || target == RETURNED;
            case OVERDUE -> target == RETURNED;
            case RETURNED -> false;
        };
    }
}
