package com.permittracker.domain;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * One permit or license application.
 *
 * A class, not a record, because its status changes over time. The only way to change
 * the status is changeStatus(), so the audit log can never be skipped.
 */
public class PermitApplication {

    private final UUID id;
    private final Applicant applicant;
    private final ApplicationType type;
    private ApplicationStatus status = ApplicationStatus.DRAFT;
    // TODO Day 3: add a private field that holds the history (a List of StatusChange).

    public PermitApplication(UUID id, Applicant applicant, ApplicationType type) {
        this.id = id;
        this.applicant = applicant;
        this.type = type;
    }

    /**
     * Moves to {@code next} and adds a StatusChange to the history.
     *
     * @throws InvalidStatusChangeException if the move is not allowed; nothing changes then
     */
    public void changeStatus(ApplicationStatus next, String changedBy, Instant when) {
        // TODO Day 3
        throw new UnsupportedOperationException("TODO Day 3");
    }

    /** Every change so far, oldest first. Callers must not be able to modify it. */
    public List<StatusChange> history() {
        // TODO Day 3: returning the field itself would let callers edit the audit log.
        throw new UnsupportedOperationException("TODO Day 3");
    }

    /** When it was submitted, or empty if it is still a draft. */
    public Optional<Instant> submittedAt() {
        // TODO Day 3
        throw new UnsupportedOperationException("TODO Day 3");
    }

    /** When it was approved or denied, or empty. Withdrawing is not a decision. */
    public Optional<Instant> decidedAt() {
        // TODO Day 3
        throw new UnsupportedOperationException("TODO Day 3");
    }

    public UUID id() {
        return id;
    }

    public Applicant applicant() {
        return applicant;
    }

    public ApplicationType type() {
        return type;
    }

    public ApplicationStatus status() {
        return status;
    }
}
