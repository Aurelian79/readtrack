package com.readtrack.goal.dto;

import jakarta.validation.constraints.Min;

public record GoalRequest(
        @Min(0) Integer targetBooks,
        @Min(0) Integer targetPages,
        @Min(0) Integer targetMinutes
) {
}
