package com.readtrack.analytics.controller;

import com.readtrack.analytics.dto.HeatmapResponse;
import com.readtrack.analytics.service.AnalyticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/analytics/heatmap")
@RequiredArgsConstructor
public class HeatmapController {

    private final AnalyticsService analyticsService;

    @GetMapping
    public ResponseEntity<HeatmapResponse> heatmap(@RequestParam(required = false) Integer year) {
        return ResponseEntity.ok(analyticsService.heatmap(year));
    }
}
