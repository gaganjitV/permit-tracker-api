package com.permittracker.api;

import com.permittracker.domain.ApplicationType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** The JSON someone sends to start an application. Their email comes from their login. */
public record CreateApplicationRequest(
        @NotBlank @Size(max = 200) String applicantName,
        @NotNull ApplicationType type) {
}
