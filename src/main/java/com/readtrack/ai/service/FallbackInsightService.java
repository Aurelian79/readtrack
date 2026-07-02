package com.readtrack.ai.service;

import com.readtrack.ai.dto.InsightResponse;
import com.readtrack.analytics.dto.DashboardResponse;
import com.readtrack.analytics.service.AnalyticsService;
import com.readtrack.book.entity.UserBook;
import com.readtrack.book.enums.ReadingStatus;
import com.readtrack.book.repository.UserBookRepository;
import com.readtrack.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class FallbackInsightService {

    private final AnalyticsService analyticsService;
    private final UserBookRepository userBookRepository;
    private final UserService userService;
    private final AiPromptContextService contextService;
    private final AiResponseSanitizer sanitizer;

    public InsightResponse generate(int year) {
        AiPromptContextService.ReaderAiContext context = contextService.buildReaderContext(year);
        List<UserBook> library = userBookRepository.findByUserIdWithBook(userService.currentUser().getId());
        DashboardResponse dashboard = analyticsService.dashboard(year);
        List<String> insights = new ArrayList<>();

        UserBook activeBook = activeBook(library);
        AiPromptContextService.BookSnapshot activeSnapshot = activeSnapshot(context);

        if (dashboard.totalMinutes() == 0) {
            insights.add("Start by logging a short reading session so ReadTrack can learn your habits.");
        } else {
            addPaceInsight(insights, activeSnapshot, dashboard);
            addSessionInsight(insights, dashboard);
            addStreakInsight(insights, dashboard);
        }

        addGenreInsight(insights, dashboard, activeBook);

        return new InsightResponse(insights);
    }

    private void addPaceInsight(List<String> insights, AiPromptContextService.BookSnapshot activeSnapshot, DashboardResponse dashboard) {
        if (activeSnapshot != null && activeSnapshot.pageCount() != null && activeSnapshot.completionPercentage() != null && dashboard.averagePagesPerHour() > 0) {
            int remainingPages = Math.max(0, activeSnapshot.pageCount() - (int) Math.round(activeSnapshot.pageCount() * activeSnapshot.completionPercentage() / 100.0));
            double remainingHours = remainingPages / dashboard.averagePagesPerHour();
            long finishDays = Math.max(1, Math.round(remainingHours / Math.max(0.25, dashboard.averageSessionMinutes() / 60.0)));
            insights.add("At your current pace, finishing " + activeSnapshot.title() + " could take roughly " + finishDays + " more reading days.");
        }
    }

    private void addSessionInsight(List<String> insights, DashboardResponse dashboard) {
        insights.add("Your average session is " + Math.round(dashboard.averageSessionMinutes()) + " minutes, which suggests habit-building momentum more than long deep-work reading right now.");
    }

    private void addStreakInsight(List<String> insights, DashboardResponse dashboard) {
        insights.add(dashboard.currentStreakDays() > 0
                ? "Your " + dashboard.currentStreakDays() + "-day streak is the strongest growth lever on your profile; keeping it alive will improve both pace and recommendation quality."
                : "A session today would not just restart your streak, it would materially improve the AI's confidence about your real reading pattern.");
    }

    private void addGenreInsight(List<String> insights, DashboardResponse dashboard, UserBook activeBook) {
        if (!dashboard.favoriteGenres().isEmpty() && activeBook != null) {
            String topGenre = topGenreName(dashboard);
            insights.add("Your shelf leans toward " + topGenre + ", which helps explain why a large, historically rooted novel like " + activeBook.getBook().getTitle() + " appeals to you.");
        } else if (!dashboard.favoriteGenres().isEmpty()) {
            String topGenre = topGenreName(dashboard);
            insights.add("Your shelf is beginning to cluster around " + topGenre + ", which is an early sign of a real taste pattern rather than random book selection.");
        }
    }

    private String topGenreName(DashboardResponse dashboard) {
        return dashboard.favoriteGenres().entrySet().stream()
                .max(Comparator.comparingLong(Map.Entry::getValue))
                .map(Map.Entry::getKey)
                .orElse("unknown");
    }

    private UserBook activeBook(List<UserBook> library) {
        return library.stream()
                .filter(item -> item.getStatus() == ReadingStatus.READING)
                .findFirst()
                .orElse(null);
    }

    private AiPromptContextService.BookSnapshot activeSnapshot(AiPromptContextService.ReaderAiContext context) {
        return context.books().stream()
                .filter(book -> "READING".equals(book.status()))
                .findFirst()
                .orElse(null);
    }
}
