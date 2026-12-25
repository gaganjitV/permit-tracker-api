package com.permittracker.service;

import java.util.Locale;

/** The logged-in person making the request. */
public record CurrentUser(String email, boolean staff) {

    /** Cleaned the same way as an Applicant's email, so the two can be compared. */
    public CurrentUser {
        email = email.strip().toLowerCase(Locale.ROOT);
    }
}
