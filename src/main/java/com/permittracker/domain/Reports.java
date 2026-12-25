package com.permittracker.domain;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Numbers for managers. One version uses Java streams, the other uses SQL. */
public interface Reports {

    /** Statuses with no applications are left out. */
    Map<ApplicationStatus, Long> countByStatus();

    /** Types with no applications are left out. */
    Map<ApplicationType, Long> countByType();

    /** One line for each clerk who approved or denied something, in order of email. */
    List<ClerkDecisions> decisionsByClerk();

    /** Average time from submitted to approved or denied. Empty if nothing is decided yet. */
    Optional<Duration> averageProcessingTime();
}
