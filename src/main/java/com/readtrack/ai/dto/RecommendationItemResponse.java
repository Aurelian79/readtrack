package com.readtrack.ai.dto;

public record RecommendationItemResponse(
        String title,
        String author,
        String genre,
        String reason,
        String recommendationType,
        int confidence
) {
}
