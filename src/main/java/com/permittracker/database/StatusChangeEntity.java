package com.permittracker.database;

import com.permittracker.domain.ApplicationStatus;
import com.permittracker.domain.StatusChange;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;

/** One row of the status_changes table. Many rows belong to one application. */
@Entity
@Table(name = "status_changes")
class StatusChangeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "application_id")
    private ApplicationEntity application;

    @Enumerated(EnumType.STRING)
    private ApplicationStatus fromStatus;

    @Enumerated(EnumType.STRING)
    private ApplicationStatus toStatus;

    private String changedBy;
    private Instant changedAt;

    protected StatusChangeEntity() {
    }

    StatusChangeEntity(ApplicationEntity application, StatusChange change) {
        this.application = application;
        this.fromStatus = change.from();
        this.toStatus = change.to();
        this.changedBy = change.changedBy();
        this.changedAt = change.changedAt();
    }

    ApplicationStatus toStatus() {
        return toStatus;
    }

    String changedBy() {
        return changedBy;
    }

    Instant changedAt() {
        return changedAt;
    }
}
