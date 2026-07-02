package com.readtrack.reading.service;

import com.readtrack.book.entity.Book;
import com.readtrack.book.service.BookMapper;
import com.readtrack.book.service.BookService;
import com.readtrack.reading.dto.CreateSessionRequest;
import com.readtrack.reading.dto.QuickLogRequest;
import com.readtrack.reading.dto.PageTurnRequest;
import com.readtrack.reading.dto.SessionActionResponse;
import com.readtrack.reading.dto.SessionResponse;
import com.readtrack.reading.dto.StartSessionRequest;
import com.readtrack.reading.entity.ReadingSession;
import com.readtrack.reading.entity.ReadingSource;
import com.readtrack.reading.entity.ReadingSessionStatus;
import com.readtrack.reading.repository.ReadingSessionRepository;
import com.readtrack.user.entity.User;
import com.readtrack.user.service.UserService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class ReadingSessionService {

    private static final Pattern NUMBER = Pattern.compile("(\\d+)");
    private static final int MAX_QUICKLOG_NUMBER = 100000;

    private final ReadingSessionRepository sessionRepository;
    private final BookService bookService;
    private final BookMapper bookMapper;
    private final UserService userService;
    private final EntityManager entityManager;

    public SessionActionResponse start(StartSessionRequest request) {
        User user = userService.currentUser();
        Book book = bookService.findOwnedBook(request.bookId());
        validatePageNumber(request.pageNumber(), book);

        LocalDateTime now = LocalDateTime.now();

        ReadingSession existing = sessionRepository
                .findFirstByUserIdAndBookIdAndStatusOrderByStartedAtDesc(user.getId(), book.getId(), ReadingSessionStatus.ACTIVE)
                .orElse(null);

        ReadingSession session;
        if (existing != null) {
            session = entityManager.find(ReadingSession.class, existing.getId(), LockModeType.PESSIMISTIC_WRITE);
            if (session == null) {
                session = createNewActiveSession(user, book, request.pageNumber(), now);
            }
        } else {
            session = createNewActiveSession(user, book, request.pageNumber(), now);
        }

        if (session.getCurrentPage() == null && request.pageNumber() != null) {
            session.setCurrentPage(request.pageNumber());
            session.setPageStart(request.pageNumber());
            session.setPageEnd(request.pageNumber());
        }

        return actionResponse(accrue(session, request.pageNumber(), now, true));
    }

    private ReadingSession createNewActiveSession(User user, Book book, Integer pageNumber, LocalDateTime now) {
        return sessionRepository.save(ReadingSession.builder()
                .user(user)
                .book(book)
                .startedAt(now)
                .endedAt(now)
                .durationMinutes(0)
                .activeSeconds(0L)
                .pagesRead(0)
                .pageStart(pageNumber == null ? 1 : pageNumber)
                .pageEnd(pageNumber == null ? 1 : pageNumber)
                .currentPage(pageNumber == null ? 1 : pageNumber)
                .lastEventAt(now)
                .status(ReadingSessionStatus.ACTIVE)
                .source(ReadingSource.PDF_READER)
                .build());
    }

    private void validatePageNumber(Integer pageNumber, Book book) {
        if (pageNumber != null) {
            if (pageNumber < 1) {
                throw new IllegalArgumentException("Page number must be at least 1");
            }
            if (book.getPageCount() != null && pageNumber > book.getPageCount()) {
                throw new IllegalArgumentException("Page number exceeds total pages in the book");
            }
        }
    }

    public SessionActionResponse pageTurn(UUID sessionId, PageTurnRequest request) {
        ReadingSession session = currentSession(sessionId);
        validatePageNumber(request.pageNumber(), session.getBook());
        return actionResponse(accrue(session, request.pageNumber(), LocalDateTime.now(), false));
    }

    public SessionActionResponse pause(UUID sessionId, PageTurnRequest request) {
        ReadingSession session = currentSession(sessionId);
        validatePageNumber(request.pageNumber(), session.getBook());
        ReadingSession updated = accrue(session, request.pageNumber(), LocalDateTime.now(), false);
        updated.setStatus(ReadingSessionStatus.PAUSED);
        updated.setEndedAt(LocalDateTime.now());
        return actionResponse(updated);
    }

    public SessionActionResponse resume(UUID sessionId, PageTurnRequest request) {
        ReadingSession session = currentSession(sessionId);
        if (session.getStatus() == ReadingSessionStatus.COMPLETED) {
            throw new IllegalArgumentException("Cannot resume a completed session");
        }
        validatePageNumber(request.pageNumber(), session.getBook());
        LocalDateTime now = LocalDateTime.now();
        if (request.pageNumber() != null) {
            session.setCurrentPage(request.pageNumber());
            session.setPageEnd(request.pageNumber());
        }
        session.setStatus(ReadingSessionStatus.ACTIVE);
        session.setLastEventAt(now);
        return actionResponse(sessionRepository.save(session));
    }

    public SessionActionResponse close(UUID sessionId, PageTurnRequest request) {
        ReadingSession session = currentSession(sessionId);
        validatePageNumber(request.pageNumber(), session.getBook());
        ReadingSession updated = accrue(session, request.pageNumber(), LocalDateTime.now(), false);
        updated.setStatus(ReadingSessionStatus.COMPLETED);
        updated.setEndedAt(LocalDateTime.now());
        return actionResponse(updated);
    }

    public SessionResponse create(CreateSessionRequest request) {
        User user = userService.currentUser();
        Book book = bookService.findOwnedBook(request.bookId());

        Integer pageStart = request.pageStart();
        Integer pageEnd = request.pageEnd();
        if (pageStart != null && pageEnd != null && pageEnd < pageStart) {
            throw new IllegalArgumentException("pageEnd must be >= pageStart");
        }

        LocalDateTime endedAt = request.endedAt() == null ? LocalDateTime.now() : request.endedAt();
        LocalDateTime startedAt = request.startedAt();
        Integer duration = request.durationMinutes();

        if (startedAt == null && duration != null) {
            startedAt = endedAt.minusMinutes(duration);
        }
        if (startedAt == null) {
            startedAt = endedAt.minusMinutes(30);
        }
        if (duration == null) {
            duration = Math.max(1, (int) Duration.between(startedAt, endedAt).toMinutes());
        }

        int pagesRead = request.pagesRead() == null
                ? pagesFromRange(pageStart, pageEnd)
                : request.pagesRead();

        ReadingSession session = sessionRepository.save(ReadingSession.builder()
                .user(user)
                .book(book)
                .startedAt(startedAt)
                .endedAt(endedAt)
                .durationMinutes(duration)
                .pagesRead(pagesRead)
                .activeSeconds((long) duration * 60)
                .pageStart(pageStart)
                .pageEnd(pageEnd)
                .currentPage(pageEnd != null ? pageEnd : pageStart)
                .lastEventAt(endedAt)
                .status(ReadingSessionStatus.COMPLETED)
                .source(request.source() == null ? ReadingSource.MANUAL : request.source())
                .build());

        return toResponse(session);
    }

    public SessionResponse quickLog(QuickLogRequest request) {
        String text = request.text().toLowerCase();
        int amount = firstNumber(text);
        if (amount <= 0) {
            throw new IllegalArgumentException("Quick log must include a positive number");
        }
        if (amount > MAX_QUICKLOG_NUMBER) {
            throw new IllegalArgumentException("Quick log number is too large");
        }

        boolean minutes = text.contains("minute") || text.contains("min") || text.contains("hour");
        int duration = text.contains("hour") ? amount * 60 : (minutes ? amount : 30);
        int pages = minutes ? 0 : amount;

        return create(new CreateSessionRequest(
                request.bookId(),
                LocalDateTime.now().minusMinutes(duration),
                LocalDateTime.now(),
                duration,
                pages,
                null,
                null,
                ReadingSource.MANUAL
        ));
    }

    public List<SessionResponse> mySessions() {
        User user = userService.currentUser();
        return sessionRepository.findByUserIdOrderByStartedAtDesc(user.getId()).stream()
                .map(this::toResponse)
                .toList();
    }

    public List<SessionResponse> activeSessions() {
        User user = userService.currentUser();
        return sessionRepository.findByUserIdAndStatusOrderByStartedAtDesc(user.getId(), ReadingSessionStatus.ACTIVE).stream()
                .map(this::toResponse)
                .toList();
    }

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

    private ReadingSession currentSession(UUID sessionId) {
        User user = userService.currentUser();
        ReadingSession session = sessionRepository.findByIdAndUserId(sessionId, user.getId())
                .orElseThrow(() -> new IllegalArgumentException("Reading session not found"));
        return entityManager.find(ReadingSession.class, session.getId(), LockModeType.PESSIMISTIC_WRITE);
    }

    private ReadingSession accrue(ReadingSession session, Integer newPage, LocalDateTime now, boolean forceCurrentPage) {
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
            Integer current = session.getCurrentPage() == null ? newPage : session.getCurrentPage();
            if (newPage > current) {
                session.setPagesRead(session.getPagesRead() + (newPage - current));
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
        return sessionRepository.save(session);
    }

    private SessionActionResponse actionResponse(ReadingSession session) {
        return new SessionActionResponse(
                session.getId(),
                session.getStatus(),
                session.getCurrentPage(),
                session.getPagesRead(),
                session.getDurationMinutes()
        );
    }

    private int pagesFromRange(Integer start, Integer end) {
        if (start == null || end == null) {
            return 0;
        }
        return Math.max(0, end - start + 1);
    }

    private int firstNumber(String text) {
        Matcher matcher = NUMBER.matcher(text);
        if (!matcher.find()) {
            return 0;
        }
        try {
            return Integer.parseInt(matcher.group(1));
        } catch (NumberFormatException ex) {
            return MAX_QUICKLOG_NUMBER + 1;
        }
    }
}
