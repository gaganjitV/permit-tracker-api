package com.permittracker.database;

import com.permittracker.domain.ApplicationStatus;
import com.permittracker.domain.ApplicationType;
import com.permittracker.domain.Note;
import com.permittracker.domain.PermitApplication;
import com.permittracker.domain.StatusChange;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * One row of the permit_applications table.
 *
 * Kept apart from PermitApplication: this class knows about tables, that one knows the rules.
 */
@Entity
@Table(name = "permit_applications")
class ApplicationEntity {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "applicant_id")
    private ApplicantEntity applicant;

    @Enumerated(EnumType.STRING)
    private ApplicationType type;

    @Enumerated(EnumType.STRING)
    private ApplicationStatus status;

    @Version
    private Long version;

    /** The database fills this in. */
    @Column(insertable = false, updatable = false)
    private Instant createdAt;

    @OneToMany(mappedBy = "application", cascade = CascadeType.ALL)
    @OrderBy("id")
    private List<StatusChangeEntity> history = new ArrayList<>();

    @OneToMany(mappedBy = "application", cascade = CascadeType.ALL)
    @OrderBy("id")
    private List<NoteEntity> notes = new ArrayList<>();

    protected ApplicationEntity() {
    }

    ApplicationEntity(UUID id, ApplicantEntity applicant, ApplicationType type) {
        this.id = id;
        this.applicant = applicant;
        this.type = type;
    }

    /** Copies the status and any new history lines and notes from the domain object. */
    void updateFrom(PermitApplication application) {
        status = application.status();
        List<StatusChange> changes = application.history();
        for (StatusChange change : changes.subList(history.size(), changes.size())) {
            history.add(new StatusChangeEntity(this, change));
        }
        List<Note> allNotes = application.notes();
        for (Note note : allNotes.subList(notes.size(), allNotes.size())) {
            notes.add(new NoteEntity(this, note));
        }
    }

    /** Rebuilds the domain object by replaying its history, so the status rules run again. */
    PermitApplication toDomain() {
        PermitApplication application = new PermitApplication(id, applicant.toDomain(), type);
        for (StatusChangeEntity change : history) {
            application.changeStatus(change.toStatus(), change.changedBy(), change.changedAt());
        }
        for (NoteEntity note : notes) {
            application.addNote(note.toDomain());
        }
        return application;
    }
}
