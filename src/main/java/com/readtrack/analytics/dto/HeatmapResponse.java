package com.readtrack.analytics.dto;

import java.util.List;

public record HeatmapResponse(
        int year,
        List<HeatmapDayResponse> days
) {
}
