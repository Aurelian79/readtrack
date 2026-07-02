package com.readtrack.goal.dto;

import java.util.UUID;

public record GoalResponse(
        UUID id,
        Integer year,
        Integer targetBooks,
        Integer targetPages,
        Integer targetMinutes,
        Long completedBooks,
        Long pagesRead,
        Long minutesRead,
        double booksProgress,
        double pagesProgress,
        double minutesProgress
) {
}
