package com.readtrack.reading.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record QuickLogRequest(
        @NotNull UUID bookId,
        @NotBlank String text
) {
}
