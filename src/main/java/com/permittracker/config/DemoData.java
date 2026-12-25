package com.permittracker.config;

import static com.permittracker.domain.ApplicationStatus.*;
import static com.permittracker.domain.ApplicationType.*;

import com.permittracker.domain.Applicant;
import com.permittracker.domain.ApplicantRepository;
import com.permittracker.domain.ApplicationRepository;
import com.permittracker.domain.ApplicationStatus;
import com.permittracker.domain.ApplicationType;
import com.permittracker.domain.Note;
import com.permittracker.domain.PermitApplication;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Made-up applications, so the web page is not empty when you start without a database.
 * Set app.demo-data to false in application-memory.yml to start with nothing.
 */
@Component
@Profile("memory")
@ConditionalOnProperty("app.demo-data")
public class DemoData implements CommandLineRunner {

    private static final String CLERK = "clerk@example.com";

    private final ApplicationRepository applications;
    private final ApplicantRepository applicants;
    private final Clock clock;

    public DemoData(ApplicationRepository applications, ApplicantRepository applicants, Clock clock) {
        this.applications = applications;
        this.applicants = applicants;
        this.clock = clock;
    }

    /** Spring calls this once, right after the app starts. */
    @Override
    public void run(String... args) {
        add("Ana Lopez", BUILDING_PERMIT, 30, SUBMITTED, IN_REVIEW, APPROVED);
        add("Ana Lopez", EVENT_PERMIT, 6, SUBMITTED);
        add("Ana Lopez", BUSINESS_LICENSE, 1);
        add("Ben Carter", BUSINESS_LICENSE, 12, SUBMITTED, IN_REVIEW);
        add("Ben Carter", BUILDING_PERMIT, 25, SUBMITTED, IN_REVIEW, DENIED);
        add("Maya Chen", BUILDING_PERMIT, 9, SUBMITTED);
        add("Omar Haddad", BUSINESS_LICENSE, 4, SUBMITTED);
        add("Priya Nair", BUILDING_PERMIT, 18, SUBMITTED, IN_REVIEW, NEEDS_INFO);
        add("Lucas Weber", EVENT_PERMIT, 21, SUBMITTED, IN_REVIEW, APPROVED);
        add("Grace Kim", BUILDING_PERMIT, 40, SUBMITTED, IN_REVIEW, APPROVED);
        add("Diego Ramos", BUILDING_PERMIT, 2, SUBMITTED);
        add("Hana Sato", EVENT_PERMIT, 15, SUBMITTED, WITHDRAWN);
    }

    /** The first move happens daysAgo, and each one after it a day later. */
    private void add(String name, ApplicationType type, int daysAgo, ApplicationStatus... moves) {
        String email = name.split(" ")[0].toLowerCase() + "@example.com";
        Applicant applicant = applicants.findByEmail(email).orElseGet(() -> {
            Applicant created = new Applicant(UUID.randomUUID(), name, email);
            applicants.save(created);
            return created;
        });

        PermitApplication application = new PermitApplication(UUID.randomUUID(), applicant, type);
        Instant when = clock.instant().minus(Duration.ofDays(daysAgo));
        for (ApplicationStatus next : moves) {
            boolean byApplicant = next == SUBMITTED || next == WITHDRAWN;
            application.changeStatus(next, byApplicant ? email : CLERK, when);
            if (next == NEEDS_INFO) {
                application.addNote(new Note("The site drawing is missing. Please send it.", CLERK, when));
            }
            when = when.plus(Duration.ofDays(1));
        }
        applications.save(application);
    }
}
