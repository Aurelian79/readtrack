package com.readtrack.reading.dto;

import com.readtrack.reading.entity.ReadingSource;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;
import java.util.UUID;

public record CreateSessionRequest(
        @NotNull UUID bookId,
        LocalDateTime startedAt,
        LocalDateTime endedAt,
        @Min(1) Integer durationMinutes,
        @Min(0) Integer pagesRead,
        @Min(1) Integer pageStart,
        @Min(1) Integer pageEnd,
        ReadingSource source
) {
}
