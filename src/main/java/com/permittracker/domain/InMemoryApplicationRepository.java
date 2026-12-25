package com.permittracker.domain;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Keeps applications in a Map. Data is lost when the program stops. */
public class InMemoryApplicationRepository implements ApplicationRepository {

    // LinkedHashMap keeps the order things were added; a plain HashMap does not.
    private final Map<UUID, PermitApplication> applications = new LinkedHashMap<>();

    @Override
    public void save(PermitApplication application) {
        applications.put(application.id(), application);
    }

    @Override
    public Optional<PermitApplication> findById(UUID id) {
        return Optional.ofNullable(applications.get(id));
    }

    @Override
    public List<PermitApplication> findByStatus(ApplicationStatus status) {
        List<PermitApplication> matches = new ArrayList<>();
        for (PermitApplication application : applications.values()) {
            if (application.status() == status) {
                matches.add(application);
            }
        }
        return matches;
    }

    @Override
    public List<PermitApplication> findByApplicantEmail(String email) {
        List<PermitApplication> matches = new ArrayList<>();
        for (PermitApplication application : applications.values()) {
            if (application.applicant().email().equals(email)) {
                matches.add(application);
            }
        }
        return matches;
    }

    @Override
    public List<PermitApplication> findAll() {
        return List.copyOf(applications.values());
    }

    @Override
    public void deleteById(UUID id){
        applications.remove(id);
    }
}
