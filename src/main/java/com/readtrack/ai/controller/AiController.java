package com.readtrack.ai.controller;

import com.readtrack.ai.dto.*;
import com.readtrack.ai.service.AiService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AiController {

    private final AiService aiService;

    @PostMapping("/insights")
    public ResponseEntity<InsightResponse> insights(@RequestParam(required = false) Integer year) {
        return ResponseEntity.ok(aiService.insights(year));
    }

    @PostMapping("/recommendations")
    public ResponseEntity<RecommendationResponse> recommendations() {
        return ResponseEntity.ok(aiService.recommendations());
    }

    @PostMapping("/summaries")
    public ResponseEntity<SummaryResponse> summarize(@Valid @RequestBody SummaryRequest request) {
        return ResponseEntity.ok(aiService.summarize(request));
    }

    @GetMapping("/reading-profile")
    public ResponseEntity<ReadingProfileResponse> profile() {
        return ResponseEntity.ok(aiService.profile());
    }
}
