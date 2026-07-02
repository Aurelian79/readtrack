package com.readtrack.analytics.dto;

import java.time.LocalDate;

public record HeatmapDayResponse(
        LocalDate date,
        long minutesRead,
        long pagesRead,
        int intensity
) {
}
