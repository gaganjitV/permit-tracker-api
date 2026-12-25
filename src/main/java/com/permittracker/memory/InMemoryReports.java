package com.permittracker.memory;

import com.permittracker.domain.ApplicationReport;
import com.permittracker.domain.ApplicationRepository;
import com.permittracker.domain.ApplicationStatus;
import com.permittracker.domain.ApplicationType;
import com.permittracker.domain.ClerkDecisions;
import com.permittracker.domain.Reports;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Loads every application and counts with streams. Fine for a demo, slow for a real office. */
public class InMemoryReports implements Reports {

    private final ApplicationRepository applications;

    public InMemoryReports(ApplicationRepository applications) {
        this.applications = applications;
    }

    @Override
    public Map<ApplicationStatus, Long> countByStatus() {
        return new ApplicationReport(applications.findAll()).countByStatus();
    }

    @Override
    public Map<ApplicationType, Long> countByType() {
        return new ApplicationReport(applications.findAll()).countByType();
    }

    @Override
    public List<ClerkDecisions> decisionsByClerk() {
        return new ApplicationReport(applications.findAll()).decisionsByClerk();
    }

    @Override
    public Optional<Duration> averageProcessingTime() {
        return new ApplicationReport(applications.findAll()).averageProcessingTime();
    }
}
