package com.permittracker.domain;

/** Thrown when someone tries a move the status rules forbid, such as DRAFT to APPROVED. */
public class InvalidStatusChangeException extends RuntimeException {

    public InvalidStatusChangeException(ApplicationStatus from, ApplicationStatus to) {
        super("Cannot move an application from " + from + " to " + to);
    }
}
