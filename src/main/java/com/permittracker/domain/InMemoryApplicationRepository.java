package com.permittracker.domain;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Keeps applications in a Map. Data is lost when the program stops. */
public class InMemoryApplicationRepository implements ApplicationRepository {

    // TODO Day 4: add a Map field. Which Map keeps insertion order?

    @Override
    public void save(PermitApplication application) {
        throw new UnsupportedOperationException("TODO Day 4");
    }

    @Override
    public Optional<PermitApplication> findById(UUID id) {
        throw new UnsupportedOperationException("TODO Day 4");
    }

    @Override
    public List<PermitApplication> findByStatus(ApplicationStatus status) {
        throw new UnsupportedOperationException("TODO Day 4");
    }

    @Override
    public List<PermitApplication> findAll() {
        throw new UnsupportedOperationException("TODO Day 4");
    }
}
