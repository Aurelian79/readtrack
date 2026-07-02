package com.readtrack.analytics.controller;

import com.readtrack.analytics.dto.DashboardResponse;
import com.readtrack.analytics.service.AnalyticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/analytics")
@RequiredArgsConstructor
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    @GetMapping("/dashboard")
    public ResponseEntity<DashboardResponse> dashboard(@RequestParam(required = false) Integer year) {
        return ResponseEntity.ok(analyticsService.dashboard(year));
    }
}
