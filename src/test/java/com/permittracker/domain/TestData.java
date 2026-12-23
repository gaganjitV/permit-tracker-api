package com.permittracker.domain;

import java.time.Instant;
import java.util.UUID;

/** Shared helpers for the tests. */
final class TestData {

    static final Instant JAN_1 = Instant.parse("2027-01-01T17:00:00Z");

    private TestData() {
    }

    static PermitApplication draft() {
        Applicant applicant = new Applicant(UUID.randomUUID(), "Ana Lopez", "ana@example.com");
        return new PermitApplication(UUID.randomUUID(), applicant, ApplicationType.BUILDING_PERMIT);
    }

    static PermitApplication submitted(Instant when) {
        PermitApplication application = draft();
        application.changeStatus(ApplicationStatus.SUBMITTED, "ana", when);
        return application;
    }

    static PermitApplication decided(ApplicationStatus decision, Instant submitted, Instant decided) {
        PermitApplication application = submitted(submitted);
        application.changeStatus(ApplicationStatus.IN_REVIEW, "clerk", submitted.plusSeconds(60));
        application.changeStatus(decision, "clerk", decided);
        return application;
    }
}
