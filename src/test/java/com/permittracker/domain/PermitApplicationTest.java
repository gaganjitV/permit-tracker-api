package com.permittracker.domain;

import static com.permittracker.domain.ApplicationStatus.*;
import static com.permittracker.domain.TestData.JAN_1;
import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class PermitApplicationTest {

    @Test
    void startsAsADraftWithNoHistory() {
        PermitApplication application = TestData.draft();
        assertEquals(DRAFT, application.status());
        assertTrue(application.history().isEmpty());
        assertEquals(Optional.empty(), application.submittedAt());
    }

    @Test
    void recordsEveryChangeInOrder() {
        PermitApplication application = TestData.submitted(JAN_1);
        Instant later = JAN_1.plusSeconds(3600);
        application.changeStatus(IN_REVIEW, "clerk", later);

        assertEquals(IN_REVIEW, application.status());
        assertEquals(List.of(
                new StatusChange(DRAFT, SUBMITTED, "ana", JAN_1),
                new StatusChange(SUBMITTED, IN_REVIEW, "clerk", later)), application.history());
    }

    @Test
    void aForbiddenMoveThrowsAndChangesNothing() {
        PermitApplication application = TestData.draft();
        assertThrows(InvalidStatusChangeException.class,
                () -> application.changeStatus(APPROVED, "clerk", JAN_1));
        assertEquals(DRAFT, application.status());
        assertTrue(application.history().isEmpty());
    }

    @Test
    void callersCannotEditTheHistory() {
        PermitApplication application = TestData.submitted(JAN_1);
        List<StatusChange> history = application.history();
        assertThrows(UnsupportedOperationException.class, () -> history.remove(0));
        assertEquals(1, application.history().size());
    }

    @Test
    void knowsWhenItWasSubmittedAndDecided() {
        Instant decision = JAN_1.plusSeconds(86_400);
        PermitApplication application = TestData.decided(DENIED, JAN_1, decision);
        assertEquals(Optional.of(JAN_1), application.submittedAt());
        assertEquals(Optional.of(decision), application.decidedAt());
    }

    @Test
    void withdrawingIsNotADecision() {
        PermitApplication application = TestData.submitted(JAN_1);
        application.changeStatus(WITHDRAWN, "ana", JAN_1.plusSeconds(60));
        assertEquals(Optional.empty(), application.decidedAt());
    }

    @Test
    void keepsNotesInOrderAndReadOnly() {
        PermitApplication application = TestData.draft();
        Note first = new Note("  Missing the site drawing ", "clerk", JAN_1);
        Note second = new Note("Drawing received", "clerk", JAN_1.plusSeconds(60));
        application.addNote(first);
        application.addNote(second);

        assertEquals("Missing the site drawing", first.text());
        assertEquals(List.of(first, second), application.notes());
        assertThrows(UnsupportedOperationException.class, () -> application.notes().remove(0));
    }

    @Test
    void aNoteNeedsText() {
        assertThrows(IllegalArgumentException.class, () -> new Note("  ", "clerk", JAN_1));
    }
}
