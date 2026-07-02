package com.readtrack.reading.controller;

import com.readtrack.reading.dto.ProgressResponse;
import com.readtrack.reading.dto.ProgressUpdateRequest;
import com.readtrack.reading.service.ReadingProgressService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/reading-progress")
@RequiredArgsConstructor
public class ReadingProgressController {

    private final ReadingProgressService readingProgressService;

    @PutMapping("/{bookId}")
    public ResponseEntity<ProgressResponse> update(
            @PathVariable UUID bookId,
            @Valid @RequestBody ProgressUpdateRequest request
    ) {
        return ResponseEntity.ok(readingProgressService.update(bookId, request));
    }

    @GetMapping("/{bookId}")
    public ResponseEntity<ProgressResponse> get(@PathVariable UUID bookId) {
        return ResponseEntity.ok(readingProgressService.get(bookId));
    }
}
