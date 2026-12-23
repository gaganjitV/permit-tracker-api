package com.permittracker.domain;

import java.util.Objects;
import java.util.UUID;

/** A person or business applying. Must never exist in an invalid state. */
public record Applicant(UUID id, String name, String email) {

    public Applicant {

        Objects.requireNonNull(id, "Applicant id must not be null");
        Objects.requireNonNull(name, "Applicant name must not be null");
        Objects.requireNonNull(email, "Applicant email must not be null");

        name = name.strip();
        email = email.strip();
        email = email.toLowerCase();

        if(name.isBlank()) {
            throw new IllegalArgumentException("Applicant name must not be blank");
        }
        if(!email.contains("@")) {
            throw new IllegalArgumentException("Email address must contain @");
        }



    }
}
