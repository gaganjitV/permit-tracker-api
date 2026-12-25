package com.permittracker.domain;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Where applications are stored. The rest of the code depends on this interface only,
 * so in Week 3 a database version can replace the in-memory one.
 */
public interface ApplicationRepository {

    /** Adds the application, or replaces the one with the same id. */
    void save(PermitApplication application);

    Optional<PermitApplication> findById(UUID id);

    List<PermitApplication> findByStatus(ApplicationStatus status);

    /** Expects a cleaned-up email, as {@link Applicant} stores it. */
    List<PermitApplication> findByApplicantEmail(String email);

    /** All applications, in the order they were first saved. */
    List<PermitApplication> findAll();

    void deleteById(UUID id);
}
