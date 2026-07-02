package com.readtrack.reading.dto;

import com.readtrack.reading.entity.ReadingSessionStatus;

import java.util.UUID;

public record SessionActionResponse(
        UUID sessionId,
        ReadingSessionStatus status,
        Integer currentPage,
        Integer pagesRead,
        Integer durationMinutes
) {
}
