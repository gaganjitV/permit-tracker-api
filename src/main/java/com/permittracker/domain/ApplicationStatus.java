package com.permittracker.domain;


public enum ApplicationStatus {
    DRAFT,
    SUBMITTED,
    IN_REVIEW,
    NEEDS_INFO,
    APPROVED,
    DENIED,
    WITHDRAWN;

    /** True if an application can move from this status to next. */
    public boolean canMoveTo(ApplicationStatus next) {
        return switch (this) {
            case DRAFT -> next == SUBMITTED || next == WITHDRAWN;
            case SUBMITTED -> next == IN_REVIEW || next == WITHDRAWN;
            case IN_REVIEW -> next == APPROVED || next == DENIED || next == WITHDRAWN || next == NEEDS_INFO;
            case NEEDS_INFO -> next == IN_REVIEW || next == WITHDRAWN;
            case APPROVED, DENIED, WITHDRAWN -> false;

        };
    }


    /** True for APPROVED, DENIED and WITHDRAWN. */
    public boolean isFinal() {
        return this == APPROVED || this == DENIED || this == WITHDRAWN;
        }
    }

