package com.readtrack.analytics.dto;

public record WrappedResponse(
        int year,
        long totalBooks,
        long totalPages,
        double totalHours,
        String topGenre,
        String topAuthor,
        int longestStreakDays,
        String mostActiveMonth,
        double averageDailyMinutes,
        int readingConsistencyScore
) {
}
