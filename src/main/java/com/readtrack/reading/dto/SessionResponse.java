package com.readtrack.reading.dto;

import com.readtrack.book.dto.response.BookResponse;
import com.readtrack.reading.entity.ReadingSessionStatus;
import com.readtrack.reading.entity.ReadingSource;

import java.time.LocalDateTime;
import java.util.UUID;

public record SessionResponse(
        UUID id,
        BookResponse book,
        LocalDateTime startedAt,
        LocalDateTime endedAt,
        Integer durationMinutes,
        Integer pagesRead,
        Integer pageStart,
        Integer pageEnd,
        Integer currentPage,
        ReadingSessionStatus status,
        ReadingSource source
) {
}
