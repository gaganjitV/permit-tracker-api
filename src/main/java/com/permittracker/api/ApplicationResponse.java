package com.permittracker.api;

import com.permittracker.domain.ApplicationStatus;
import com.permittracker.domain.ApplicationType;
import com.permittracker.domain.PermitApplication;
import java.time.Instant;
import java.util.UUID;

/** The JSON we send back. Kept apart from PermitApplication so the two can change separately. */
public record ApplicationResponse(
        UUID id,
        String applicantName,
        String applicantEmail,
        ApplicationType type,
        ApplicationStatus status,
        Instant submittedAt,
        Instant decidedAt) {

    static ApplicationResponse from(PermitApplication application) {
        return new ApplicationResponse(
                application.id(),
                application.applicant().name(),
                application.applicant().email(),
                application.type(),
                application.status(),
                application.submittedAt().orElse(null),
                application.decidedAt().orElse(null));
    }
}
