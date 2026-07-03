package com.readtrack.book.dto.response;

import com.readtrack.book.enums.ReadingStatus;

import java.time.LocalDateTime;
import java.util.UUID;

public record UserBookResponse(
        UUID id,
        BookResponse book,
        ReadingStatus status,
        LocalDateTime startedAt,
        LocalDateTime finishedAt,
        Integer rating,
        boolean favorite
) {
}
