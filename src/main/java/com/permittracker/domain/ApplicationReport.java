package com.permittracker.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Collectors;

/** Numbers for the report endpoint. */
public class ApplicationReport {

    private final List<PermitApplication> applications;

    public ApplicationReport(List<PermitApplication> applications) {
        this.applications = List.copyOf(applications);
    }

    /** How many applications are in each status. Statuses with none are left out. */
    public Map<ApplicationStatus, Long> countByStatus() {
        return applications.stream()
                .collect(Collectors.groupingBy(PermitApplication::status, Collectors.counting()));
    }

    /** How many applications there are of each type. Types with none are left out. */
    public Map<ApplicationType, Long> countByType() {
        return applications.stream()
                .collect(Collectors.groupingBy(PermitApplication::type, Collectors.counting()));
    }

    /** Average time from submitted to approved/denied. Empty if nothing is decided yet. */
    public Optional<Duration> averageProcessingTime() {
        List<PermitApplication> decided = applications.stream()
                .filter(application -> application.decidedAt().isPresent())
                .toList();
        if (decided.isEmpty()) {
            return Optional.empty();
        }

        Duration total = Duration.ZERO;
        for (PermitApplication application : decided) {
            Instant submitted = application.submittedAt().orElseThrow();
            Instant decision = application.decidedAt().orElseThrow();
            total = total.plus(Duration.between(submitted, decision));
        }
        return Optional.of(total.dividedBy(decided.size()));
    }

    /** One line for each clerk who approved or denied something, in order of email. */
    public List<ClerkDecisions> decisionsByClerk() {
        Map<String, List<Duration>> timesByClerk = new TreeMap<>();
        for (PermitApplication application : applications) {
            for (StatusChange change : application.history()) {
                if (change.to() == ApplicationStatus.APPROVED || change.to() == ApplicationStatus.DENIED) {
                    Instant submitted = application.submittedAt().orElseThrow();
                    timesByClerk.computeIfAbsent(change.changedBy(), clerk -> new ArrayList<>())
                            .add(Duration.between(submitted, change.changedAt()));
                }
            }
        }

        List<ClerkDecisions> lines = new ArrayList<>();
        timesByClerk.forEach((clerk, times) -> {
            Duration total = times.stream().reduce(Duration.ZERO, Duration::plus);
            lines.add(new ClerkDecisions(clerk, times.size(), total.dividedBy(times.size())));
        });
        return lines;
    }

    /** Submitted but not in a final status, longest-waiting first. */
    public List<PermitApplication> waitingLongestFirst() {
        return applications.stream()
                .filter(application -> application.submittedAt().isPresent())
                .filter(application -> !application.status().isFinal())
                .sorted(Comparator.comparing(application -> application.submittedAt().orElseThrow()))
                .toList();
    }
}
