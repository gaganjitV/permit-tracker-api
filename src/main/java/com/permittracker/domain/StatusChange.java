package com.permittracker.domain;

import java.time.Instant;

/** One line of the audit log. Done for you: this is all a record needs to be. */
public record StatusChange(
        ApplicationStatus from,
        ApplicationStatus to,
        String changedBy,
        Instant changedAt) {
}
