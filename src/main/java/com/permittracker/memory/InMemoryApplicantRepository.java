package com.permittracker.memory;

import com.permittracker.domain.Applicant;
import com.permittracker.domain.ApplicantRepository;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Keeps applicants in a Map, with their email as the key. */
public class InMemoryApplicantRepository implements ApplicantRepository {

    private final Map<String, Applicant> applicants = new HashMap<>();

    @Override
    public void save(Applicant applicant) {
        applicants.put(applicant.email(), applicant);
    }

    @Override
    public Optional<Applicant> findByEmail(String email) {
        return Optional.ofNullable(applicants.get(email));
    }
}
