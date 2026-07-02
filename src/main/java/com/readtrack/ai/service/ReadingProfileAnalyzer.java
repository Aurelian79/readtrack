package com.readtrack.ai.service;

import com.readtrack.ai.dto.ReadingProfileResponse;
import com.readtrack.analytics.dto.DashboardResponse;
import com.readtrack.analytics.service.AnalyticsService;
import com.readtrack.book.entity.UserBook;
import com.readtrack.book.enums.ReadingStatus;
import com.readtrack.book.repository.UserBookRepository;
import com.readtrack.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class ReadingProfileAnalyzer {

    private final AnalyticsService analyticsService;
    private final UserBookRepository userBookRepository;
    private final UserService userService;
    private final AiResponseSanitizer sanitizer;

    public ReadingProfileResponse analyze() {
        List<UserBook> library = userBookRepository.findByUserIdWithBook(userService.currentUser().getId());
        DashboardResponse dashboard = analyticsService.dashboard(LocalDate.now().getYear());
        String topGenre = topGenre(dashboard);
        UserBook activeBook = activeBook(library);

        if (topGenre != null && sanitizer.isClassicLike(topGenre, activeBook == null ? null : activeBook.getBook().getTitle())) {
            return new ReadingProfileResponse(
                    "Classic Explorer",
                    "You lean toward ambitious, foundational works and seem comfortable spending time with long-form literary journeys instead of lighter, fast-finish reads."
            );
        }
        if (dashboard.currentStreakDays() >= 7) {
            return new ReadingProfileResponse(
                    "Consistency Builder",
                    "Your strongest signal right now is habit formation: you are building momentum through repeat sessions and turning reading into a routine."
            );
        }
        if (dashboard.averageSessionMinutes() >= 25) {
            return new ReadingProfileResponse(
                    "Deep Scholar",
                    "Your sessions suggest patient, immersive reading. You appear more interested in depth and sustained focus than quick consumption."
            );
        }
        return new ReadingProfileResponse(
                "Momentum Reader",
                "You are in an early momentum-building phase: shorter sessions, active curiosity, and a shelf that can evolve quickly as your taste signal sharpens."
        );
    }

    private String topGenre(DashboardResponse dashboard) {
        return dashboard.favoriteGenres().entrySet().stream()
                .max(Comparator.comparingLong(Map.Entry::getValue))
                .map(Map.Entry::getKey)
                .orElse(null);
    }

    private UserBook activeBook(List<UserBook> library) {
        return library.stream()
                .filter(item -> item.getStatus() == ReadingStatus.READING)
                .findFirst()
                .orElse(null);
    }
}
