package com.readtrack.reading.service;

import com.readtrack.book.service.BookMapper;
import com.readtrack.reading.dto.SessionActionResponse;
import com.readtrack.reading.dto.SessionResponse;
import com.readtrack.reading.entity.ReadingSession;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ReadingSessionMapper {

    private final BookMapper bookMapper;

    public SessionResponse toResponse(ReadingSession session) {
        return new SessionResponse(
                session.getId(),
                bookMapper.toResponse(session.getBook()),
                session.getStartedAt(),
                session.getEndedAt(),
                session.getDurationMinutes(),
                session.getPagesRead(),
                session.getPageStart(),
                session.getPageEnd(),
                session.getCurrentPage(),
                session.getStatus(),
                session.getSource()
        );
    }

    public SessionActionResponse toActionResponse(ReadingSession session) {
        return new SessionActionResponse(
                session.getId(),
                session.getStatus(),
                session.getCurrentPage(),
                session.getPagesRead(),
                session.getDurationMinutes()
        );
    }
}
