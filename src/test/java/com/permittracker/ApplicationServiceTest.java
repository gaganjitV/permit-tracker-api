package com.permittracker;

import static com.permittracker.domain.ApplicationStatus.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.permittracker.domain.Applicant;
import com.permittracker.domain.ApplicantRepository;
import com.permittracker.domain.ApplicationRepository;
import com.permittracker.domain.ApplicationType;
import com.permittracker.domain.InvalidStatusChangeException;
import com.permittracker.domain.Note;
import com.permittracker.domain.PermitApplication;
import com.permittracker.service.ApplicationNotFoundException;
import com.permittracker.service.ApplicationService;
import com.permittracker.service.CurrentUser;
import com.permittracker.service.NotAllowedException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Tests the service alone. A mock is a stand-in: we tell it what to answer, then check
 * how it was used. No Spring and no database, so these run fast.
 */
class ApplicationServiceTest {

    private static final Instant NOW = Instant.parse("2027-01-04T17:00:00Z");
    private static final CurrentUser ANA = new CurrentUser("ana@example.com", false);
    private static final CurrentUser BEN = new CurrentUser("ben@example.com", false);
    private static final CurrentUser CLERK = new CurrentUser("clerk@example.com", true);

    private final ApplicationRepository applications = mock();
    private final ApplicantRepository applicants = mock();
    private final ApplicationService service =
            new ApplicationService(applications, applicants, Clock.fixed(NOW, ZoneOffset.UTC));

    private final PermitApplication draft = new PermitApplication(UUID.randomUUID(),
            new Applicant(UUID.randomUUID(), "Ana Lopez", "ana@example.com"), ApplicationType.BUILDING_PERMIT);

    @BeforeEach
    void theRepositoryHasAnasDraft() {
        when(applications.findById(draft.id())).thenReturn(Optional.of(draft));
    }

    @Test
    void submittingSavesTheChangeWithWhoAndWhen() {
        service.changeStatus(draft.id(), SUBMITTED, ANA);

        assertThat(draft.status()).isEqualTo(SUBMITTED);
        assertThat(draft.history().getFirst().changedBy()).isEqualTo("ana@example.com");
        assertThat(draft.submittedAt()).contains(NOW);
        verify(applications).save(draft);
    }

    @Test
    void anApplicantCannotApprove() {
        assertThatThrownBy(() -> service.changeStatus(draft.id(), APPROVED, ANA))
                .isInstanceOf(NotAllowedException.class);
        verify(applications, never()).save(any());
    }

    @Test
    void staffCannotSkipTheReview() {
        assertThatThrownBy(() -> service.changeStatus(draft.id(), APPROVED, CLERK))
                .isInstanceOf(InvalidStatusChangeException.class);
        verify(applications, never()).save(any());
    }

    @Test
    void someoneElsesApplicationLooksMissing() {
        assertThatThrownBy(() -> service.find(draft.id(), BEN))
                .isInstanceOf(ApplicationNotFoundException.class);
    }

    @Test
    void aReturningPersonKeepsTheSameApplicant() {
        when(applicants.findByEmail("ana@example.com")).thenReturn(Optional.of(draft.applicant()));

        PermitApplication second = service.create("Ana Lopez", ApplicationType.EVENT_PERMIT, ANA);

        assertThat(second.applicant()).isEqualTo(draft.applicant());
        verify(applicants, never()).save(any());
    }

    @Test
    void onlyStaffCanAddNotes() {
        assertThatThrownBy(() -> service.addNote(draft.id(), "Looks good to me", ANA))
                .isInstanceOf(NotAllowedException.class);
        verify(applications, never()).save(any());

        service.addNote(draft.id(), "Missing the site drawing", CLERK);
        assertThat(draft.notes()).containsExactly(new Note("Missing the site drawing", "clerk@example.com", NOW));
        verify(applications).save(draft);
    }

    @Test
    void anApplicantCanDeleteTheirOwnDraft() {
        service.delete(draft.id(), ANA);

        verify(applications).deleteById(draft.id());
    }

    @Test
    void aSubmittedApplicationCannotBeDeleted() {
        service.changeStatus(draft.id(), SUBMITTED, ANA);

        assertThatThrownBy(() -> service.delete(draft.id(), ANA))
                .isInstanceOf(NotAllowedException.class);
        verify(applications, never()).deleteById(any());
    }

    @Test
    void onlyTheOwnerCanDeleteADraft() {
        assertThatThrownBy(() -> service.delete(draft.id(), CLERK))
                .isInstanceOf(NotAllowedException.class);
        assertThatThrownBy(() -> service.delete(draft.id(), BEN))
                .isInstanceOf(ApplicationNotFoundException.class);
        verify(applications, never()).deleteById(any());
    }
}
