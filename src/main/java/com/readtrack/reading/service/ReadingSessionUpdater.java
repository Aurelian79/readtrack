package com.readtrack.reading.service;

import com.readtrack.reading.entity.ReadingSession;
import com.readtrack.reading.entity.ReadingSessionStatus;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDateTime;

@Component
public class ReadingSessionUpdater {

    public void accrue(ReadingSession session, Integer newPage, LocalDateTime now, boolean forceCurrentPage) {
        if (session.getLastEventAt() != null && session.getStatus() == ReadingSessionStatus.ACTIVE) {
            long seconds = Duration.between(session.getLastEventAt(), now).getSeconds();
            if (seconds > 0) {
                session.setActiveSeconds((session.getActiveSeconds() == null ? 0L : session.getActiveSeconds()) + seconds);
                session.setDurationMinutes((int) Math.max(1L, Math.round(session.getActiveSeconds() / 60.0)));
            }
        } else if (session.getActiveSeconds() == null) {
            session.setActiveSeconds(0L);
        }

        if (newPage != null) {
            Integer currentPage = session.getCurrentPage() == null ? newPage : session.getCurrentPage();
            if (newPage > currentPage) {
                session.setPagesRead(session.getPagesRead() + (newPage - currentPage));
            }
            if (session.getPageStart() == null) {
                session.setPageStart(newPage);
            }
            session.setCurrentPage(newPage);
            session.setPageEnd(newPage);
        } else if (forceCurrentPage && session.getCurrentPage() == null) {
            session.setCurrentPage(1);
            session.setPageStart(1);
            session.setPageEnd(1);
        }

        session.setLastEventAt(now);
    }
}
