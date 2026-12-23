package com.permittracker.domain;

import static org.junit.jupiter.api.Assertions.*;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class Day2ApplicantTest {

    private final UUID id = UUID.randomUUID();

    @Test
    void cleansUpNameAndEmail() {
        Applicant applicant = new Applicant(id, "  Ana Lopez ", " Ana@Example.COM ");
        assertEquals("Ana Lopez", applicant.name());
        assertEquals("ana@example.com", applicant.email());
    }

    @Test
    void rejectsNulls() {
        assertThrows(NullPointerException.class, () -> new Applicant(null, "Ana", "a@example.com"));
        assertThrows(NullPointerException.class, () -> new Applicant(id, null, "a@example.com"));
        assertThrows(NullPointerException.class, () -> new Applicant(id, "Ana", null));
    }

    @Test
    void rejectsBlankName() {
        assertThrows(IllegalArgumentException.class, () -> new Applicant(id, "   ", "a@example.com"));
    }

    @Test
    void rejectsEmailWithoutAtSign() {
        assertThrows(IllegalArgumentException.class, () -> new Applicant(id, "Ana", "example.com"));
    }

    @Test
    void recordsWithTheSameValuesAreEqual() {
        assertEquals(new Applicant(id, "Ana", "a@example.com"), new Applicant(id, "Ana ", "A@example.com"));
    }
}
