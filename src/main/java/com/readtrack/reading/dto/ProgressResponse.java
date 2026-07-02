package com.readtrack.reading.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record ProgressResponse(
        UUID bookId,
        Integer pageNumber,
        Integer paragraphNumber,
        Integer lineNumber,
        String anchorText,
        BigDecimal completionPercentage
) {
}
