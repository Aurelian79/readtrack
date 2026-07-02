package com.readtrack.reading.controller;

import com.readtrack.reading.dto.CreateSessionRequest;
import com.readtrack.reading.dto.PageTurnRequest;
import com.readtrack.reading.dto.SessionResponse;
import com.readtrack.reading.dto.SessionActionResponse;
import com.readtrack.reading.dto.StartSessionRequest;
import com.readtrack.reading.service.ReadingSessionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/reading-sessions")
@RequiredArgsConstructor
public class ReadingSessionController {

    private final ReadingSessionService readingSessionService;

    @PostMapping
    public ResponseEntity<SessionResponse> create(@Valid @RequestBody CreateSessionRequest request) {
        return ResponseEntity.ok(readingSessionService.create(request));
    }

    @PostMapping("/start")
    public ResponseEntity<SessionActionResponse> start(@Valid @RequestBody StartSessionRequest request) {
        return ResponseEntity.ok(readingSessionService.start(request));
    }

    @GetMapping
    public ResponseEntity<List<SessionResponse>> mySessions() {
        return ResponseEntity.ok(readingSessionService.mySessions());
    }

    @GetMapping("/active")
    public ResponseEntity<List<SessionResponse>> activeSessions() {
        return ResponseEntity.ok(readingSessionService.activeSessions());
    }

    @PatchMapping("/{sessionId}/page")
    public ResponseEntity<SessionActionResponse> pageTurn(
            @PathVariable UUID sessionId,
            @Valid @RequestBody PageTurnRequest request
    ) {
        return ResponseEntity.ok(readingSessionService.pageTurn(sessionId, request));
    }

    @PostMapping("/{sessionId}/pause")
    public ResponseEntity<SessionActionResponse> pause(
            @PathVariable UUID sessionId,
            @Valid @RequestBody PageTurnRequest request
    ) {
        return ResponseEntity.ok(readingSessionService.pause(sessionId, request));
    }

    @PostMapping("/{sessionId}/resume")
    public ResponseEntity<SessionActionResponse> resume(
            @PathVariable UUID sessionId,
            @Valid @RequestBody PageTurnRequest request
    ) {
        return ResponseEntity.ok(readingSessionService.resume(sessionId, request));
    }

    @PostMapping("/{sessionId}/close")
    public ResponseEntity<SessionActionResponse> close(
            @PathVariable UUID sessionId,
            @Valid @RequestBody PageTurnRequest request
    ) {
        return ResponseEntity.ok(readingSessionService.close(sessionId, request));
    }
}
