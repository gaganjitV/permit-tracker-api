package com.permittracker.database;

import com.permittracker.domain.ApplicationStatus;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring turns each method name into a query. findByStatusOrderByCreatedAt becomes:
 * SELECT ... FROM permit_applications WHERE status = ? ORDER BY created_at
 *
 * @EntityGraph loads the applicant and history in the same query. Without it, a list of
 * 100 applications would run 200 more queries (the "N+1" problem).
 */
interface ApplicationTable extends JpaRepository<ApplicationEntity, UUID> {

    @EntityGraph(attributePaths = {"applicant", "history"})
    List<ApplicationEntity> findByStatusOrderByCreatedAt(ApplicationStatus status);

    @EntityGraph(attributePaths = {"applicant", "history"})
    List<ApplicationEntity> findAllByOrderByCreatedAt();

    /** ApplicantEmail means "the email of the applicant", so Spring joins the two tables. */
    @EntityGraph(attributePaths = {"applicant", "history"})
    List<ApplicationEntity> findByApplicantEmailOrderByCreatedAt(String email);
}
