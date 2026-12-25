package com.permittracker.config;

import com.permittracker.domain.ApplicantRepository;
import com.permittracker.domain.ApplicationRepository;
import com.permittracker.domain.InMemoryApplicationRepository;
import com.permittracker.domain.Reports;
import com.permittracker.memory.InMemoryApplicantRepository;
import com.permittracker.memory.InMemoryReports;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/**
 * Picks the in-memory versions when the "memory" profile is on. With "postgres", Spring
 * finds the classes in the database package instead. Nothing else in the app changes.
 */
@Configuration
@Profile("memory")
public class MemoryConfig {

    @Bean
    ApplicationRepository applicationRepository() {
        return new InMemoryApplicationRepository();
    }

    @Bean
    ApplicantRepository applicantRepository() {
        return new InMemoryApplicantRepository();
    }

    @Bean
    Reports reports(ApplicationRepository applications) {
        return new InMemoryReports(applications);
    }
}
