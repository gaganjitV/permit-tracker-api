package com.permittracker.domain;

import java.util.UUID;

/** A person or business applying. Must never exist in an invalid state. */
public record Applicant(UUID id, String name, String email) {

    public Applicant {
        // TODO Day 2: this is a "compact constructor". It runs before the fields are set,
        // and you can reassign the parameters (name = ...), which is how you clean them up.
        //   - id, name or email null       -> NullPointerException (see Objects.requireNonNull)
        //   - name blank                   -> IllegalArgumentException
        //   - email without an '@'         -> IllegalArgumentException
        //   - strip spaces around name and email; store email in lower case
    }
}
