package com.readtrack.ai.service;

import com.readtrack.analytics.dto.DashboardResponse;
import com.readtrack.analytics.service.AnalyticsService;
import com.readtrack.book.entity.Book;
import com.readtrack.book.entity.BookFile;
import com.readtrack.book.entity.UserBook;
import com.readtrack.book.repository.BookFileRepository;
import com.readtrack.book.repository.UserBookRepository;
import com.readtrack.goal.entity.ReadingGoal;
import com.readtrack.goal.repository.ReadingGoalRepository;
import com.readtrack.reading.entity.ReadingProgress;
import com.readtrack.reading.entity.ReadingSession;
import com.readtrack.reading.repository.ReadingProgressRepository;
import com.readtrack.reading.repository.ReadingSessionRepository;
import com.readtrack.common.util.StringUtil;
import com.readtrack.user.entity.User;
import com.readtrack.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AiPromptContextService {

    private final AnalyticsService analyticsService;
    private final UserBookRepository userBookRepository;
    private final ReadingSessionRepository readingSessionRepository;
    private final ReadingProgressRepository readingProgressRepository;
    private final BookFileRepository bookFileRepository;
    private final ReadingGoalRepository readingGoalRepository;
    private final UserService userService;

    public ReaderAiContext buildReaderContext(Integer year) {
        User user = userService.currentUser();
        int selectedYear = year == null ? LocalDate.now().getYear() : year;
        DashboardResponse dashboard = analyticsService.dashboard(selectedYear);
        List<UserBook> library = userBookRepository.findByUserIdWithBook(user.getId());
        List<ReadingSession> allSessions = readingSessionRepository.findByUserIdOrderByStartedAtDesc(user.getId());
        List<ReadingSession> recentSessions = allSessions.stream().limit(8).toList();
        ReadingGoal goal = readingGoalRepository.findByUserIdAndYear(user.getId(), selectedYear).orElse(null);

        List<UUID> bookIds = library.stream().map(ub -> ub.getBook().getId()).toList();

        // Batch load progress and files for all books
        Map<UUID, ReadingProgress> progressMap = batchLoadProgress(user.getId(), bookIds);
        Map<UUID, BookFile> fileMap = batchLoadFiles(bookIds);

        return new ReaderAiContext(
                user.getDisplayName() == null || user.getDisplayName().isBlank() ? user.getEmail() : user.getDisplayName(),
                selectedYear,
                new ReaderStats(
                        dashboard.totalBooks(),
                        dashboard.completedBooks(),
                        dashboard.totalPages(),
                        dashboard.totalMinutes(),
                        dashboard.totalHours(),
                        dashboard.averageSessionMinutes(),
                        dashboard.averagePagesPerHour(),
                        dashboard.currentStreakDays(),
                        dashboard.longestStreakDays(),
                        dashboard.favoriteGenres()
                ),
                goal == null ? null : new GoalSnapshot(goal.getTargetBooks(), goal.getTargetPages(), goal.getTargetMinutes()),
                library.stream().limit(20).map(item -> toBookSnapshot(item, allSessions, progressMap, fileMap)).toList(),
                recentSessions.stream().map(this::toSessionSnapshot).toList()
        );
    }

    public LibrarySummaryContext buildLibrarySummaryContext(String focus) {
        User user = userService.currentUser();
        List<UserBook> library = userBookRepository.findByUserIdWithBook(user.getId());
        List<ReadingSession> sessions = readingSessionRepository.findByUserIdOrderByStartedAtDesc(user.getId());

        List<UUID> bookIds = library.stream().map(ub -> ub.getBook().getId()).toList();
        Map<UUID, ReadingProgress> progressMap = batchLoadProgress(user.getId(), bookIds);
        Map<UUID, BookFile> fileMap = batchLoadFiles(bookIds);

        return new LibrarySummaryContext(
                user.getDisplayName() == null || user.getDisplayName().isBlank() ? user.getEmail() : user.getDisplayName(),
                StringUtil.blankToNull(focus),
                library.stream().limit(24).map(item -> toBookSnapshot(item, sessions, progressMap, fileMap)).toList()
        );
    }

    private Map<UUID, ReadingProgress> batchLoadProgress(UUID userId, List<UUID> bookIds) {
        if (bookIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return readingProgressRepository.findByUserIdAndBookIdIn(userId, bookIds).stream()
                .collect(Collectors.toMap(p -> p.getBook().getId(), Function.identity()));
    }

    private Map<UUID, BookFile> batchLoadFiles(List<UUID> bookIds) {
        if (bookIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return bookFileRepository.findByBookIdIn(bookIds).stream()
                .collect(Collectors.toMap(f -> f.getBook().getId(), Function.identity(),
                        (existing, replacement) -> existing));
    }

    private BookSnapshot toBookSnapshot(UserBook userBook, List<ReadingSession> sessions,
                                         Map<UUID, ReadingProgress> progressMap,
                                         Map<UUID, BookFile> fileMap) {
        Book book = userBook.getBook();
        UUID bookId = book.getId();
        List<ReadingSession> bookSessions = sessions.stream()
                .filter(session -> session.getBook().getId().equals(bookId))
                .limit(6)
                .toList();
        ReadingProgress progress = progressMap.get(bookId);
        BookFile bookFile = fileMap.get(bookId);

        // Only include a minimal text excerpt for AI safety - user must explicitly opt in for full text
        String textSample = null;
        if (bookFile != null && bookFile.getExtractedTextSample() != null && !bookFile.getExtractedTextSample().isBlank()) {
            String sample = bookFile.getExtractedTextSample();
            textSample = sample.length() > 200 ? sample.substring(0, 200) + "..." : sample;
        }

        return new BookSnapshot(
                book.getTitle(),
                StringUtil.blankToNull(book.getAuthor()),
                StringUtil.blankToNull(book.getGenre()),
                userBook.getStatus().name(),
                userBook.getRating(),
                userBook.isFavorite(),
                book.getPageCount(),
                StringUtil.blankToNull(book.getDescription()),
                progress == null ? null : progress.getPageNumber(),
                progress == null || progress.getCompletionPercentage() == null ? null : progress.getCompletionPercentage().doubleValue(),
                bookSessions.stream().mapToInt(ReadingSession::getDurationMinutes).sum(),
                bookSessions.stream().mapToInt(ReadingSession::getPagesRead).sum(),
                bookSessions.isEmpty() ? null : bookSessions.getFirst().getStartedAt().toLocalDate().toString(),
                textSample
        );
    }

    private SessionSnapshot toSessionSnapshot(ReadingSession session) {
        return new SessionSnapshot(
                session.getBook().getTitle(),
                session.getDurationMinutes(),
                session.getPagesRead(),
                session.getStartedAt().toLocalDate().toString(),
                session.getSource().name()
        );
    }

    public record ReaderAiContext(
            String readerName,
            int year,
            ReaderStats stats,
            GoalSnapshot goal,
            List<BookSnapshot> books,
            List<SessionSnapshot> recentSessions
    ) {
    }

    public record ReaderStats(
            long totalBooks,
            long completedBooks,
            long totalPages,
            long totalMinutes,
            double totalHours,
            double averageSessionMinutes,
            double averagePagesPerHour,
            int currentStreakDays,
            int longestStreakDays,
            java.util.Map<String, Long> favoriteGenres
    ) {
    }

    public record GoalSnapshot(
            Integer targetBooks,
            Integer targetPages,
            Integer targetMinutes
    ) {
    }

    public record BookSnapshot(
            String title,
            String author,
            String genre,
            String status,
            Integer rating,
            boolean favorite,
            Integer pageCount,
            String description,
            Integer currentPage,
            Double completionPercentage,
            int recentMinutes,
            int recentPages,
            String lastSessionDate,
            String textSample
    ) {
    }

    public record SessionSnapshot(
            String title,
            int durationMinutes,
            int pagesRead,
            String date,
            String source
    ) {
    }

    public record LibrarySummaryContext(
            String readerName,
            String focus,
            List<BookSnapshot> books
    ) {
    }
}
