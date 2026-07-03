package com.readtrack.book.dto.request;

import com.readtrack.book.enums.ReadingStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record UserBookUpdateRequest(
        ReadingStatus status,
        @Min(1) @Max(5) Integer rating,
        Boolean favorite
) {
}
