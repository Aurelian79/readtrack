package com.readtrack.ai.service;

import com.readtrack.ai.dto.RecommendationItemResponse;
import com.readtrack.ai.dto.RecommendationResponse;
import com.readtrack.book.entity.UserBook;
import com.readtrack.book.enums.ReadingStatus;
import com.readtrack.book.repository.UserBookRepository;
import com.readtrack.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
@RequiredArgsConstructor
public class FallbackRecommendationService {

    private final UserBookRepository userBookRepository;
    private final UserService userService;
    private final AiResponseSanitizer sanitizer;

    public RecommendationResponse generate() {
        List<UserBook> library = userBookRepository.findByUserIdWithBook(userService.currentUser().getId());
        List<RecommendationItemResponse> recommendations = new ArrayList<>();

        UserBook readingBook = readingBook(library);
        if (readingBook != null && sanitizer.containsIgnoreCase(readingBook.getBook().getTitle(), "don quixote")) {
            addDonQuixoteRecommendations(recommendations);
        } else {
            addDefaultRecommendations(recommendations);
        }

        if (recommendations.isEmpty()) {
            recommendations.add(new RecommendationItemResponse(
                    "The Count of Monte Cristo",
                    "Alexandre Dumas",
                    "Adventure Classic",
                    "Based on your early reading profile, a classic with strong plot momentum and historical scale is a sensible next recommendation.",
                    "BOOK",
                    78
            ));
        }

        return new RecommendationResponse(recommendations.stream().limit(4).toList());
    }

    private void addDonQuixoteRecommendations(List<RecommendationItemResponse> recommendations) {
        recommendations.add(new RecommendationItemResponse(
                "The Count of Monte Cristo",
                "Alexandre Dumas",
                "Adventure Classic",
                "It matches your apparent interest in long-form classic adventure, dramatic momentum, and larger-than-life protagonists without repeating the exact tone of Don Quixote.",
                "BOOK",
                93
        ));
        recommendations.add(new RecommendationItemResponse(
                "Candide",
                "Voltaire",
                "Satirical Classic",
                "If Don Quixote is pulling you in through satire and commentary, Candide offers a sharper, faster companion read with similar intellectual energy.",
                "BOOK",
                89
        ));
        recommendations.add(new RecommendationItemResponse(
                "Treasure Island",
                "Robert Louis Stevenson",
                "Adventure Classic",
                "This would give you the adventure thread your current reading suggests you enjoy, but in a more accessible and momentum-friendly format.",
                "BOOK",
                85
        ));
    }

    private void addDefaultRecommendations(List<RecommendationItemResponse> recommendations) {
        recommendations.add(new RecommendationItemResponse(
                "The Three Musketeers",
                "Alexandre Dumas",
                "Adventure Classic",
                "Your current shelf suggests interest in classic storytelling and high-energy narratives, and this is a natural next bridge book.",
                "BOOK",
                86
        ));
        recommendations.add(new RecommendationItemResponse(
                "Gulliver's Travels",
                "Jonathan Swift",
                "Satirical Classic",
                "This fits readers who respond to wit, social commentary, and classic-era narrative voice rather than purely modern pacing.",
                "BOOK",
                81
        ));
    }

    private UserBook readingBook(List<UserBook> library) {
        return library.stream()
                .filter(item -> item.getStatus() == ReadingStatus.READING)
                .findFirst()
                .orElse(null);
    }
}
