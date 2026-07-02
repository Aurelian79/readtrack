package com.readtrack.reading.dto;

import jakarta.validation.constraints.NotNull;

public record PageTurnRequest(@NotNull Integer pageNumber) {
}
