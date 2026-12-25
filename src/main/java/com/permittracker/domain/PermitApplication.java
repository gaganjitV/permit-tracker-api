package com.permittracker.domain;

import java.time.Instant;
import java.util.ArrayList;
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
    private final List<StatusChange> history = new ArrayList<>();
    private final List<Note> notes = new ArrayList<>();

    public PermitApplication(UUID id, Applicant applicant, ApplicationType type) {
        this.id = id;
        this.applicant = applicant;
        this.type = type;
    }

    public void changeStatus(ApplicationStatus next, String changedBy, Instant when) {
        if (!status.canMoveTo(next)) {
            throw new InvalidStatusChangeException(status, next);
        }
        history.add(new StatusChange(status, next, changedBy, when));
        status = next;
    }

    public boolean canBeDeleted(){
        return status == ApplicationStatus.DRAFT;
    }

    /** Every change so far, oldest first. Callers must not be able to modify it. */
    public List<StatusChange> history() {
        return List.copyOf(history);
    }

    /** Notes never change the status, so they are allowed at any point. */
    public void addNote(Note note) {
        notes.add(note);
    }

    /** Every note so far, oldest first. */
    public List<Note> notes() {
        return List.copyOf(notes);
    }

    /** When it was submitted, or empty if it is still a draft. */
    public Optional<Instant> submittedAt() {
        for (StatusChange change : history) {
            if (change.to() == ApplicationStatus.SUBMITTED) {
                return Optional.of(change.changedAt());
            }
        }
        return Optional.empty();
    }

    /** When it was approved or denied, or empty. Withdrawing is not a decision. */
    public Optional<Instant> decidedAt() {
        for (StatusChange change : history) {
            if (change.to() == ApplicationStatus.APPROVED || change.to() == ApplicationStatus.DENIED) {
                return Optional.of(change.changedAt());
            }
        }
        return Optional.empty();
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
