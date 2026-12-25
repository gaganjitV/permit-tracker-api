package com.permittracker.service;

import com.permittracker.domain.Applicant;
import com.permittracker.domain.ApplicantRepository;
import com.permittracker.domain.ApplicationReport;
import com.permittracker.domain.ApplicationRepository;
import com.permittracker.domain.ApplicationStatus;
import com.permittracker.domain.ApplicationType;
import com.permittracker.domain.Note;
import com.permittracker.domain.PermitApplication;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The steps behind each request: load, check who is asking, change, save.
 *
 * It knows nothing about HTTP or SQL. The status rules stay in ApplicationStatus; this
 * class only adds who may make each move.
 */
@Service
public class ApplicationService {

    private static final Set<ApplicationStatus> APPLICANT_MOVES =
            Set.of(ApplicationStatus.SUBMITTED, ApplicationStatus.WITHDRAWN);
    private static final Set<ApplicationStatus> STAFF_MOVES =
            Set.of(ApplicationStatus.IN_REVIEW, ApplicationStatus.NEEDS_INFO,
                    ApplicationStatus.APPROVED, ApplicationStatus.DENIED);

    private final ApplicationRepository applications;
    private final ApplicantRepository applicants;
    private final Clock clock;

    // Spring passes these in. This is dependency injection.
    public ApplicationService(ApplicationRepository applications, ApplicantRepository applicants, Clock clock) {
        this.applications = applications;
        this.applicants = applicants;
        this.clock = clock;
    }

    /** Creates a draft for the logged-in person. */
    @Transactional
    public PermitApplication create(String applicantName, ApplicationType type, CurrentUser user) {
        Applicant newApplicant = new Applicant(UUID.randomUUID(), applicantName, user.email());
        Applicant applicant = applicants.findByEmail(newApplicant.email()).orElseGet(() -> {
            applicants.save(newApplicant);
            return newApplicant;
        });

        PermitApplication application = new PermitApplication(UUID.randomUUID(), applicant, type);
        applications.save(application);
        return application;
    }

    /** Staff can open any application. Applicants can open only their own. */
    @Transactional(readOnly = true)
    public PermitApplication find(UUID id, CurrentUser user) {
        PermitApplication application = applications.findById(id)
                .orElseThrow(() -> new ApplicationNotFoundException(id));
        boolean owner = application.applicant().email().equals(user.email());
        if (!user.staff() && !owner) {
            // Same answer as a missing id, so nobody can learn which ids exist.
            throw new ApplicationNotFoundException(id);
        }
        return application;
    }

    @Transactional(readOnly = true)
    public List<PermitApplication> findMine(CurrentUser user) {
        return applications.findByApplicantEmail(user.email());
    }

    /** Everything a clerk still has to finish, longest wait first. */
    @Transactional(readOnly = true)
    public List<PermitApplication> findWaiting() {
        List<PermitApplication> open = new ArrayList<>();
        open.addAll(applications.findByStatus(ApplicationStatus.SUBMITTED));
        open.addAll(applications.findByStatus(ApplicationStatus.IN_REVIEW));
        open.addAll(applications.findByStatus(ApplicationStatus.NEEDS_INFO));
        return new ApplicationReport(open).waitingLongestFirst();
    }

    @Transactional(readOnly = true)
    public List<PermitApplication> findAll() {
        return applications.findAll();
    }

    @Transactional(readOnly = true)
    public List<PermitApplication> findByStatus(ApplicationStatus status) {
        return applications.findByStatus(status);
    }

    /** The moves that fit both the status rules and this person's role. */
    @Transactional(readOnly = true)
    public List<ApplicationStatus> allowedMoves(UUID id, CurrentUser user) {
        ApplicationStatus now = find(id, user).status();
        return Stream.of(ApplicationStatus.values())
                .filter(now::canMoveTo)
                .filter(movesFor(user)::contains)
                .toList();
    }

    @Transactional
    public PermitApplication changeStatus(UUID id, ApplicationStatus next, CurrentUser user) {
        PermitApplication application = find(id, user);
        if (!movesFor(user).contains(next)) {
            throw new NotAllowedException((user.staff() ? "Staff" : "Applicants")
                    + " cannot move an application to " + next);
        }
        application.changeStatus(next, user.email(), clock.instant());
        applications.save(application);
        return application;
    }

    @Transactional
    public Note addNote(UUID id, String text, CurrentUser user) {
        PermitApplication application = find(id, user);
        if (!user.staff()) {
            throw new NotAllowedException("Only staff can add notes");
        }
        Note note = new Note(text, user.email(), clock.instant());
        application.addNote(note);
        applications.save(application);
        return note;
    }

    @Transactional
    public void delete(UUID id, CurrentUser user) {
        PermitApplication application = find(id, user);
        if (user.staff()) {
            throw new NotAllowedException("Only the applicant can delete a draft");
        }
        if (!application.canBeDeleted()) {
            throw new NotAllowedException("Only a draft can be deleted");
        }
        applications.deleteById(id);
    }

    private static Set<ApplicationStatus> movesFor(CurrentUser user) {
        return user.staff() ? STAFF_MOVES : APPLICANT_MOVES;
    }
}
