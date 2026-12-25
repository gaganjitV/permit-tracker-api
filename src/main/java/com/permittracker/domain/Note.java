package com.permittracker.domain;

import java.time.Instant;
import java.util.Objects;

/** A comment that staff leave on an application, such as "missing the site drawing". */
public record Note(String text, String author, Instant writtenAt) {

    public static final int MAX_LENGTH = 2000;

    public Note {
        Objects.requireNonNull(text, "Note text must not be null");
        Objects.requireNonNull(author, "Note author must not be null");
        Objects.requireNonNull(writtenAt, "Note time must not be null");

        text = text.strip();
        if (text.isBlank()) {
            throw new IllegalArgumentException("Note text must not be blank");
        }
        if (text.length() > MAX_LENGTH) {
            throw new IllegalArgumentException("Note text must be at most " + MAX_LENGTH + " characters");
        }
    }
}
