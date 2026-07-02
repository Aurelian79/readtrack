package com.readtrack.ai.dto;

import java.util.List;

public record SummaryResponse(
        String overview,
        List<String> readingTaste,
        List<String> readingPattern,
        List<String> genresToTry,
        List<String> nextSteps
) {
}
