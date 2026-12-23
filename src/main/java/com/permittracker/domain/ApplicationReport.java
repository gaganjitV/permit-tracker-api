package com.permittracker.domain;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Numbers for the report endpoint. Solve these with streams, not loops. */
public class ApplicationReport {

    private final List<PermitApplication> applications;

    public ApplicationReport(List<PermitApplication> applications) {
        this.applications = List.copyOf(applications);
    }

    /** How many applications are in each status. Statuses with none are left out. */
    public Map<ApplicationStatus, Long> countByStatus() {
        // TODO Day 5: Collectors.groupingBy and Collectors.counting
        throw new UnsupportedOperationException("TODO Day 5");
    }

    /** Average time from submitted to approved/denied. Empty if nothing is decided yet. */
    public Optional<Duration> averageProcessingTime() {
        // TODO Day 5: average the seconds, then turn the result back into a Duration
        throw new UnsupportedOperationException("TODO Day 5");
    }

    /** Submitted but not in a final status, longest-waiting first. */
    public List<PermitApplication> waitingLongestFirst() {
        // TODO Day 5
        throw new UnsupportedOperationException("TODO Day 5");
    }
}
