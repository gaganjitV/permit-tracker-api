package com.permittracker.database;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring writes this class for us. It reads the method name and builds the SQL. */
interface ApplicantTable extends JpaRepository<ApplicantEntity, UUID> {

    Optional<ApplicantEntity> findByEmail(String email);
}
