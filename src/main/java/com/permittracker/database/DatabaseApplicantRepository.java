package com.permittracker.database;

import com.permittracker.domain.Applicant;
import com.permittracker.domain.ApplicantRepository;
import java.util.Optional;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

@Repository
@Profile("postgres")
class DatabaseApplicantRepository implements ApplicantRepository {

    private final ApplicantTable table;

    DatabaseApplicantRepository(ApplicantTable table) {
        this.table = table;
    }

    @Override
    public void save(Applicant applicant) {
        table.save(new ApplicantEntity(applicant));
    }

    @Override
    public Optional<Applicant> findByEmail(String email) {
        return table.findByEmail(email).map(ApplicantEntity::toDomain);
    }
}
