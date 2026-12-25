package com.permittracker.database;

import com.permittracker.domain.Note;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;

/** One row of the notes table. Many notes belong to one application. */
@Entity
@Table(name = "notes")
class NoteEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "application_id")
    private ApplicationEntity application;

    private String text;
    private String author;
    private Instant writtenAt;

    protected NoteEntity() {
    }

    NoteEntity(ApplicationEntity application, Note note) {
        this.application = application;
        this.text = note.text();
        this.author = note.author();
        this.writtenAt = note.writtenAt();
    }

    Note toDomain() {
        return new Note(text, author, writtenAt);
    }
}
