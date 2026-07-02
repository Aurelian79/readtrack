package com.readtrack.goal.controller;

import com.readtrack.goal.dto.GoalRequest;
import com.readtrack.goal.dto.GoalResponse;
import com.readtrack.goal.service.GoalService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/goals")
@RequiredArgsConstructor
public class GoalController {

    private final GoalService goalService;

    @PutMapping("/{year}")
    public ResponseEntity<GoalResponse> upsert(@PathVariable Integer year, @Valid @RequestBody GoalRequest request) {
        return ResponseEntity.ok(goalService.upsert(year, request));
    }

    @GetMapping("/{year}")
    public ResponseEntity<GoalResponse> get(@PathVariable Integer year) {
        return ResponseEntity.ok(goalService.get(year));
    }
}
