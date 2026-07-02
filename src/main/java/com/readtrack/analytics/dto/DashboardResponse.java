package com.readtrack.analytics.dto;

import java.util.Map;

public record DashboardResponse(
        long totalBooks,
        long completedBooks,
        long totalPages,
        long totalMinutes,
        double totalHours,
        double averageSessionMinutes,
        double averagePagesPerHour,
        int currentStreakDays,
        int longestStreakDays,
        Map<String, Long> favoriteGenres
) {
}
