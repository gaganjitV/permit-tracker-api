package com.permittracker.service;

/** The person is logged in, but their role may not do this. */
public class NotAllowedException extends RuntimeException {

    public NotAllowedException(String message) {
        super(message);
    }
}
