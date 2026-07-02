package com.readtrack.reading.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record StartSessionRequest(@NotNull UUID bookId, @Min(1) Integer pageNumber) {
}
