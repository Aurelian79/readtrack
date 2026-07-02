package com.readtrack.analytics.controller;

import com.readtrack.analytics.dto.WrappedResponse;
import com.readtrack.analytics.service.AnalyticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/wrapped")
@RequiredArgsConstructor
public class WrappedController {

    private final AnalyticsService analyticsService;

    @GetMapping("/current-year")
    public ResponseEntity<WrappedResponse> currentYear() {
        return ResponseEntity.ok(analyticsService.wrapped(LocalDate.now().getYear()));
    }

    @GetMapping("/{year}")
    public ResponseEntity<WrappedResponse> wrapped(@PathVariable Integer year) {
        return ResponseEntity.ok(analyticsService.wrapped(year));
    }
}
