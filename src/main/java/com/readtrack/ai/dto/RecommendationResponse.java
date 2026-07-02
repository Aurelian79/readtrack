package com.readtrack.ai.dto;

import java.util.List;

public record RecommendationResponse(List<RecommendationItemResponse> recommendations) {
}
