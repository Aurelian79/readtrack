package com.readtrack.reading.service;

import com.readtrack.book.entity.Book;
import com.readtrack.book.service.BookService;
import com.readtrack.reading.dto.CreateSessionRequest;
import com.readtrack.reading.dto.PageTurnRequest;
import com.readtrack.reading.dto.QuickLogRequest;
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

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class ReadingSessionService {

    private final ReadingSessionRepository sessionRepository;
    private final BookService bookService;
    private final UserService userService;
    private final EntityManager entityManager;
    private final ReadingSessionMapper readingSessionMapper;
    private final QuickLogParser quickLogParser;
    private final ReadingSessionUpdater readingSessionUpdater;
    private final ReadingSessionValidator readingSessionValidator;

    public SessionActionResponse start(StartSessionRequest request) {
        User user = userService.currentUser();
        Book book = bookService.findOwnedBook(request.bookId());

        readingSessionValidator.validatePageNumber(request.pageNumber(), book);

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

        return saveAndMapAction(session, request.pageNumber(), now, true);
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

    public SessionActionResponse pageTurn(UUID sessionId, PageTurnRequest request) {
        ReadingSession session = currentSession(sessionId);
        readingSessionValidator.validatePageNumber(request.pageNumber(), session.getBook());
        return saveAndMapAction(session, request.pageNumber(), LocalDateTime.now(), false);
    }

    public SessionActionResponse pause(UUID sessionId, PageTurnRequest request) {
        ReadingSession session = currentSession(sessionId);
        readingSessionValidator.validatePageNumber(request.pageNumber(), session.getBook());
        ReadingSession updated = saveCurrentState(session, request.pageNumber(), LocalDateTime.now(), false);
        updated.setStatus(ReadingSessionStatus.PAUSED);
        updated.setEndedAt(LocalDateTime.now());
        return readingSessionMapper.toActionResponse(updated);
    }

    public SessionActionResponse resume(UUID sessionId, PageTurnRequest request) {
        ReadingSession session = currentSession(sessionId);
        if (session.getStatus() == ReadingSessionStatus.COMPLETED) {
            throw new IllegalArgumentException("Cannot resume a completed session");
        }
        readingSessionValidator.validatePageNumber(request.pageNumber(), session.getBook());
        LocalDateTime now = LocalDateTime.now();
        if (request.pageNumber() != null) {
            session.setCurrentPage(request.pageNumber());
            session.setPageEnd(request.pageNumber());
        }
        session.setStatus(ReadingSessionStatus.ACTIVE);
        session.setLastEventAt(now);
        return readingSessionMapper.toActionResponse(sessionRepository.save(session));
    }

    public SessionActionResponse close(UUID sessionId, PageTurnRequest request) {
        ReadingSession session = currentSession(sessionId);
        readingSessionValidator.validatePageNumber(request.pageNumber(), session.getBook());
        ReadingSession updated = saveCurrentState(session, request.pageNumber(), LocalDateTime.now(), false);
        updated.setStatus(ReadingSessionStatus.COMPLETED);
        updated.setEndedAt(LocalDateTime.now());
        return readingSessionMapper.toActionResponse(updated);
    }

    public SessionResponse create(CreateSessionRequest request) {
        User user = userService.currentUser();
        Book book = bookService.findOwnedBook(request.bookId());

        Integer pageStart = request.pageStart();
        Integer pageEnd = request.pageEnd();
        readingSessionValidator.validatePageRange(pageStart, pageEnd);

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

        return readingSessionMapper.toResponse(session);
    }

    public SessionResponse quickLog(QuickLogRequest request) {
        QuickLogParser.ParsedQuickLog quickLog = quickLogParser.parse(request.text());

        return create(new CreateSessionRequest(
                request.bookId(),
                LocalDateTime.now().minusMinutes(quickLog.durationMinutes()),
                LocalDateTime.now(),
                quickLog.durationMinutes(),
                quickLog.pagesRead(),
                null,
                null,
                ReadingSource.MANUAL
        ));
    }

    public List<SessionResponse> mySessions() {
        User user = userService.currentUser();
        return sessionRepository.findByUserIdOrderByStartedAtDesc(user.getId()).stream()
                .map(readingSessionMapper::toResponse)
                .toList();
    }

    public List<SessionResponse> activeSessions() {
        User user = userService.currentUser();
        return sessionRepository.findByUserIdAndStatusOrderByStartedAtDesc(user.getId(), ReadingSessionStatus.ACTIVE).stream()
                .map(readingSessionMapper::toResponse)
                .toList();
    }

    private ReadingSession currentSession(UUID sessionId) {
        User user = userService.currentUser();
        ReadingSession session = sessionRepository.findByIdAndUserId(sessionId, user.getId())
                .orElseThrow(() -> new IllegalArgumentException("Reading session not found"));
        return entityManager.find(ReadingSession.class, session.getId(), LockModeType.PESSIMISTIC_WRITE);
    }

    private int pagesFromRange(Integer start, Integer end) {
        if (start == null || end == null) {
            return 0;
        }
        return Math.max(0, end - start + 1);
    }

    private ReadingSession saveCurrentState(ReadingSession session, Integer newPage, LocalDateTime now, boolean forceCurrentPage) {
        readingSessionUpdater.accrue(session, newPage, now, forceCurrentPage);
        return sessionRepository.save(session);
    }

    private SessionActionResponse saveAndMapAction(ReadingSession session, Integer newPage, LocalDateTime now, boolean forceCurrentPage) {
        return readingSessionMapper.toActionResponse(saveCurrentState(session, newPage, now, forceCurrentPage));
    }
}
