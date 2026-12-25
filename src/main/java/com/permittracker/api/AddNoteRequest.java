package com.permittracker.api;

import com.permittracker.domain.Note;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AddNoteRequest(@NotBlank @Size(max = Note.MAX_LENGTH) String text) {
}
