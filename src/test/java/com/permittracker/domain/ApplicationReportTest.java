package com.permittracker.domain;

import static com.permittracker.domain.ApplicationStatus.*;
import static com.permittracker.domain.TestData.JAN_1;
import static org.junit.jupiter.api.Assertions.*;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ApplicationReportTest {

    private final PermitApplication draft = TestData.draft();
    private final PermitApplication newer = TestData.submitted(JAN_1.plus(Duration.ofDays(5)));
    private final PermitApplication older = TestData.submitted(JAN_1);
    private final PermitApplication approvedInTwoDays =
            TestData.decided(APPROVED, JAN_1, JAN_1.plus(Duration.ofDays(2)));
    private final PermitApplication deniedInFourDays =
            TestData.decided(DENIED, JAN_1, JAN_1.plus(Duration.ofDays(4)));

    private final ApplicationReport report = new ApplicationReport(
            List.of(draft, newer, older, approvedInTwoDays, deniedInFourDays));

    @Test
    void countsByStatus() {
        assertEquals(Map.of(DRAFT, 1L, SUBMITTED, 2L, APPROVED, 1L, DENIED, 1L), report.countByStatus());
    }

    @Test
    void averagesOnlyDecidedApplications() {
        assertEquals(Optional.of(Duration.ofDays(3)), report.averageProcessingTime());
    }

    @Test
    void noDecisionsMeansNoAverage() {
        assertEquals(Optional.empty(), new ApplicationReport(List.of(draft, older)).averageProcessingTime());
    }

    @Test
    void listsTheLongestWaitingFirst() {
        assertEquals(List.of(older, newer), report.waitingLongestFirst());
    }

    @Test
    void countsByType() {
        assertEquals(Map.of(ApplicationType.BUILDING_PERMIT, 5L), report.countByType());
    }

    @Test
    void groupsDecisionsByClerk() {
        assertEquals(List.of(new ClerkDecisions("clerk", 2, Duration.ofDays(3))), report.decisionsByClerk());
    }
}
