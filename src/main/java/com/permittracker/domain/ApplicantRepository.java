package com.permittracker.domain;

import java.util.Optional;

/** Where applicants are stored. Email is unique, so it is how we find a returning person. */
public interface ApplicantRepository {

    void save(Applicant applicant);

    /** Expects a cleaned-up email, as {@link Applicant} stores it. */
    Optional<Applicant> findByEmail(String email);
}
