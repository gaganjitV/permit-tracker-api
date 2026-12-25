package com.permittracker.domain;

import static com.permittracker.domain.TestData.JAN_1;
import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class InMemoryApplicationRepositoryTest {

    private final ApplicationRepository repository = new InMemoryApplicationRepository();

    @Test
    void findsWhatWasSaved() {
        PermitApplication application = TestData.draft();
        repository.save(application);
        assertEquals(Optional.of(application), repository.findById(application.id()));
    }

    @Test
    void anUnknownIdIsEmptyNotNull() {
        assertEquals(Optional.empty(), repository.findById(UUID.randomUUID()));
    }

    @Test
    void savingTwiceKeepsOneCopy() {
        PermitApplication application = TestData.draft();
        repository.save(application);
        repository.save(application);
        assertEquals(1, repository.findAll().size());
    }

    @Test
    void findAllKeepsTheOrderTheyWereSaved() {
        List<PermitApplication> saved = List.of(
                TestData.draft(), TestData.draft(), TestData.draft(), TestData.draft(), TestData.draft());
        saved.forEach(repository::save);
        assertEquals(saved, repository.findAll());
    }

    @Test
    void filtersByStatus() {
        PermitApplication submitted = TestData.submitted(JAN_1);
        repository.save(TestData.draft());
        repository.save(submitted);
        assertEquals(List.of(submitted), repository.findByStatus(ApplicationStatus.SUBMITTED));
        assertTrue(repository.findByStatus(ApplicationStatus.DENIED).isEmpty());
    }

    @Test
    void filtersByApplicantEmail() {
        PermitApplication application = TestData.draft();
        repository.save(application);
        assertEquals(List.of(application), repository.findByApplicantEmail("ana@example.com"));
        assertTrue(repository.findByApplicantEmail("ben@example.com").isEmpty());
    }
}
