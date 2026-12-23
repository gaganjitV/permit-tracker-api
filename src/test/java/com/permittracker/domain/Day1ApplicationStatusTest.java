package com.permittracker.domain;

import static com.permittracker.domain.ApplicationStatus.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class Day1ApplicationStatusTest {

    private static final Map<ApplicationStatus, Set<ApplicationStatus>> ALLOWED = Map.of(
            DRAFT, Set.of(SUBMITTED, WITHDRAWN),
            SUBMITTED, Set.of(IN_REVIEW, WITHDRAWN),
            IN_REVIEW, Set.of(NEEDS_INFO, APPROVED, DENIED, WITHDRAWN),
            NEEDS_INFO, Set.of(IN_REVIEW, WITHDRAWN),
            APPROVED, Set.of(),
            DENIED, Set.of(),
            WITHDRAWN, Set.of());

    @Test
    void everyPairOfStatusesFollowsTheTable() {
        for (ApplicationStatus from : ApplicationStatus.values()) {
            for (ApplicationStatus to : ApplicationStatus.values()) {
                assertEquals(ALLOWED.get(from).contains(to), from.canMoveTo(to), from + " -> " + to);
            }
        }
    }

    @Test
    void onlyApprovedDeniedAndWithdrawnAreFinal() {
        Set<ApplicationStatus> finals = Set.of(APPROVED, DENIED, WITHDRAWN);
        for (ApplicationStatus status : ApplicationStatus.values()) {
            assertEquals(finals.contains(status), status.isFinal(), status.name());
        }
    }
}
