package com.permittracker.database;

import com.permittracker.domain.ApplicationRepository;
import com.permittracker.domain.ApplicationStatus;
import com.permittracker.domain.PermitApplication;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

/**
 * The PostgreSQL version of the filing cabinet. It keeps the same promise as
 * InMemoryApplicationRepository, so the service does not know which one it has.
 *
 * Call it inside a transaction (the service does this with @Transactional).
 */
@Repository
@Profile("postgres")
class DatabaseApplicationRepository implements ApplicationRepository {

    private final ApplicationTable applications;
    private final ApplicantTable applicants;

    DatabaseApplicationRepository(ApplicationTable applications, ApplicantTable applicants) {
        this.applications = applications;
        this.applicants = applicants;
    }

    @Override
    public void save(PermitApplication application) {
        ApplicationEntity entity = applications.findById(application.id())
                .orElseGet(() -> new ApplicationEntity(
                        application.id(),
                        applicants.getReferenceById(application.applicant().id()),
                        application.type()));
        entity.updateFrom(application);
        applications.save(entity);
    }

    @Override
    public Optional<PermitApplication> findById(UUID id) {
        return applications.findById(id).map(ApplicationEntity::toDomain);
    }

    @Override
    public List<PermitApplication> findByStatus(ApplicationStatus status) {
        return applications.findByStatusOrderByCreatedAt(status).stream()
                .map(ApplicationEntity::toDomain).toList();
    }

    @Override
    public List<PermitApplication> findByApplicantEmail(String email) {
        return applications.findByApplicantEmailOrderByCreatedAt(email).stream()
                .map(ApplicationEntity::toDomain).toList();
    }

    @Override
    public List<PermitApplication> findAll() {
        return applications.findAllByOrderByCreatedAt().stream()
                .map(ApplicationEntity::toDomain).toList();
    }

    @Override
    public void deleteById(UUID id) {
        applications.deleteById(id);
    }
}
