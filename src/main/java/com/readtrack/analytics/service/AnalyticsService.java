package com.readtrack.analytics.service;

import com.readtrack.analytics.dto.DashboardResponse;
import com.readtrack.analytics.dto.HeatmapDayResponse;
import com.readtrack.analytics.dto.HeatmapResponse;
import com.readtrack.analytics.dto.WrappedResponse;
import com.readtrack.book.entity.UserBook;
import com.readtrack.book.enums.ReadingStatus;
import com.readtrack.book.repository.UserBookRepository;
import com.readtrack.reading.entity.ReadingSession;
import com.readtrack.reading.repository.ReadingSessionRepository;
import com.readtrack.user.entity.User;
import com.readtrack.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Month;
import java.time.format.TextStyle;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AnalyticsService {

    private final ReadingSessionRepository sessionRepository;
    private final UserBookRepository userBookRepository;
    private final UserService userService;

    public DashboardResponse dashboard(Integer year) {
        User user = userService.currentUser();
        int selectedYear = year == null ? LocalDate.now().getYear() : year;
        List<ReadingSession> sessions = sessionsForYear(user, selectedYear);
        List<UserBook> library = userBookRepository.findByUserIdWithBook(user.getId());

        long totalPages = sessions.stream().mapToLong(ReadingSession::getPagesRead).sum();
        long totalSeconds = sessions.stream()
                .mapToLong(s -> s.getActiveSeconds() == null ? 0L : s.getActiveSeconds()).sum();
        long totalMinutes = Math.round(totalSeconds / 60.0);

        // Compute streaks from session dates (single pass, not double-loading)
        Set<LocalDate> sessionDates = sessions.stream()
                .map(s -> s.getStartedAt().toLocalDate())
                .collect(Collectors.toSet());

        return new DashboardResponse(
                library.size(),
                library.stream().filter(item -> item.getStatus() == ReadingStatus.COMPLETED).count(),
                totalPages,
                totalMinutes,
                totalMinutes / 60.0,
                sessions.isEmpty() ? 0 : totalMinutes / (double) sessions.size(),
                totalMinutes == 0 ? 0 : totalPages / (totalMinutes / 60.0),
                currentStreak(sessionDates),
                longestStreak(sessionDates),
                favoriteGenres(library)
        );
    }

    public HeatmapResponse heatmap(Integer year) {
        User user = userService.currentUser();
        int selectedYear = year == null ? LocalDate.now().getYear() : year;
        Map<LocalDate, List<ReadingSession>> byDate = sessionsForYear(user, selectedYear).stream()
                .collect(Collectors.groupingBy(session -> session.getStartedAt().toLocalDate()));

        LocalDate day = LocalDate.of(selectedYear, 1, 1);
        LocalDate end = LocalDate.of(selectedYear, 12, 31);
        List<HeatmapDayResponse> days = new ArrayList<>();
        while (!day.isAfter(end)) {
            List<ReadingSession> sessions = byDate.getOrDefault(day, List.of());
            long seconds = sessions.stream()
                    .mapToLong(s -> s.getActiveSeconds() == null ? 0L : s.getActiveSeconds()).sum();
            long minutes = Math.round(seconds / 60.0);
            long pages = sessions.stream().mapToLong(ReadingSession::getPagesRead).sum();
            days.add(new HeatmapDayResponse(day, minutes, pages, intensity(minutes)));
            day = day.plusDays(1);
        }
        return new HeatmapResponse(selectedYear, days);
    }

    public WrappedResponse wrapped(Integer year) {
        User user = userService.currentUser();
        int selectedYear = year == null ? LocalDate.now().getYear() : year;
        List<ReadingSession> sessions = sessionsForYear(user, selectedYear);
        List<UserBook> library = userBookRepository.findByUserIdWithBook(user.getId());
        Map<String, Long> genres = favoriteGenres(library);
        Map<String, Long> authors = library.stream()
                .map(item -> item.getBook().getAuthor())
                .filter(Objects::nonNull)
                .filter(author -> !author.isBlank())
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
        long totalSeconds = sessions.stream()
                .mapToLong(s -> s.getActiveSeconds() == null ? 0L : s.getActiveSeconds()).sum();
        long totalMinutes = Math.round(totalSeconds / 60.0);
        long activeDays = sessions.stream()
                .map(s -> s.getStartedAt().toLocalDate()).distinct().count();

        Set<LocalDate> sessionDates = sessions.stream()
                .map(s -> s.getStartedAt().toLocalDate())
                .collect(Collectors.toSet());
        int daysInYear = LocalDate.of(selectedYear, 12, 31).getDayOfYear();

        return new WrappedResponse(
                selectedYear,
                library.stream().filter(item -> item.getStatus() == ReadingStatus.COMPLETED).count(),
                sessions.stream().mapToLong(ReadingSession::getPagesRead).sum(),
                totalMinutes / 60.0,
                top(genres),
                top(authors),
                longestStreak(sessionDates),
                mostActiveMonth(sessions),
                sessions.isEmpty() ? 0 : totalMinutes / (double) daysInYear,
                Math.min(100, (int) Math.round(activeDays * 100.0 / daysInYear))
        );
    }

    public List<ReadingSession> sessionsForYear(User user, int year) {
        LocalDateTime start = LocalDate.of(year, 1, 1).atStartOfDay();
        LocalDateTime end = LocalDate.of(year, 12, 31).atTime(23, 59, 59);
        return sessionRepository.findByUserIdAndStartedAtBetweenOrderByStartedAtAsc(user.getId(), start, end);
    }

    public Map<String, Long> favoriteGenres(List<UserBook> library) {
        return library.stream()
                .map(item -> item.getBook().getGenre())
                .filter(Objects::nonNull)
                .filter(genre -> !genre.isBlank())
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
    }

    private int currentStreak(Set<LocalDate> dates) {
        int streak = 0;
        LocalDate cursor = LocalDate.now();
        // Include today in the streak check
        while (dates.contains(cursor)) {
            streak++;
            cursor = cursor.minusDays(1);
        }
        return streak;
    }

    private int longestStreak(Set<LocalDate> dates) {
        if (dates.isEmpty()) {
            return 0;
        }
        List<LocalDate> sorted = dates.stream().sorted().toList();
        int longest = 1;
        int current = 1;
        for (int i = 1; i < sorted.size(); i++) {
            if (sorted.get(i).equals(sorted.get(i - 1).plusDays(1))) {
                current++;
                longest = Math.max(longest, current);
            } else {
                current = 1;
            }
        }
        return longest;
    }

    private int intensity(long minutes) {
        if (minutes <= 0) return 0;
        if (minutes < 15) return 1;
        if (minutes < 30) return 2;
        if (minutes < 60) return 3;
        return 4;
    }

    private String top(Map<String, Long> values) {
        return values.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse("Not enough data");
    }

    private String mostActiveMonth(List<ReadingSession> sessions) {
        Map<Month, Long> minutesByMonth = sessions.stream()
                .collect(Collectors.groupingBy(
                        session -> session.getStartedAt().getMonth(),
                        Collectors.summingLong(ReadingSession::getDurationMinutes)));
        return minutesByMonth.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(entry -> entry.getKey().getDisplayName(TextStyle.FULL, Locale.ENGLISH))
                .orElse("Not enough data");
    }
}
