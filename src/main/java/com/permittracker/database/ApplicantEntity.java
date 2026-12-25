package com.permittracker.database;

import com.permittracker.domain.Applicant;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

/** One row of the applicants table. */
@Entity
@Table(name = "applicants")
class ApplicantEntity {

    @Id
    private UUID id;
    private String name;
    private String email;

    /** JPA needs an empty constructor to build objects from rows. */
    protected ApplicantEntity() {
    }

    ApplicantEntity(Applicant applicant) {
        this.id = applicant.id();
        this.name = applicant.name();
        this.email = applicant.email();
    }

    Applicant toDomain() {
        return new Applicant(id, name, email);
    }
}
