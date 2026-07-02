package com.readtrack.ai.service;

import com.readtrack.ai.dto.RecommendationItemResponse;
import com.readtrack.ai.dto.SummaryResponse;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import com.readtrack.ai.service.AiPromptContextService.BookSnapshot;
import com.readtrack.ai.service.AiPromptContextService.ReaderAiContext;
import org.springframework.stereotype.Component;

@Component
public class AiResponseSanitizer {

    public List<String> sanitizeInsights(List<String> insights) {
        if (insights == null) {
            return List.of();
        }
        return insights.stream()
                .map(this::sanitizeText)
                .filter(text -> text != null)
                .limit(5)
                .toList();
    }

    public List<RecommendationItemResponse> sanitizeRecommendations(List<RecommendationItemResponse> recommendations, Set<String> excludedTitles) {
        if (recommendations == null) {
            return List.of();
        }

        return recommendations.stream()
                .filter(item -> item != null && sanitizeText(item.reason()) != null)
                .filter(item -> isLikelyBookTitle(item.title()))
                .filter(item -> {
                    String title = sanitizeText(item.title());
                    return title != null && !excludedTitles.contains(normalizeTitle(title));
                })
                .map(item -> new RecommendationItemResponse(
                        sanitizeText(item.title()),
                        sanitizeText(item.author()),
                        sanitizeText(item.genre()),
                        sanitizeText(item.reason()),
                        "BOOK",
                        Math.max(0, Math.min(100, item.confidence()))
                ))
                .limit(4)
                .toList();
    }

    public Set<String> excludedRecommendationTitles(ReaderAiContext context) {
        Set<String> excluded = new HashSet<>();
        context.books().stream()
                .filter(book -> List.of("READING", "COMPLETED", "ABANDONED").contains(book.status()))
                .map(BookSnapshot::title)
                .filter(Objects::nonNull)
                .map(this::normalizeTitle)
                .forEach(excluded::add);
        return excluded;
    }

    public SummaryResponse sanitizeSummary(AiService.AiSummaryPayload payload) {
        if (payload == null) {
            return null;
        }

        String overview = sanitizeText(payload.overview());
        if (overview == null) {
            return null;
        }

        return new SummaryResponse(
                overview,
                sanitizeBulletList(payload.readingTaste(), 5),
                sanitizeBulletList(payload.readingPattern(), 5),
                sanitizeBulletList(payload.genresToTry(), 5),
                sanitizeBulletList(payload.nextSteps(), 5)
        );
    }

    public List<String> sanitizeBulletList(List<String> values, int limit) {
        if (values == null) {
            return List.of();
        }
        return values.stream()
                .map(this::sanitizeText)
                .filter(text -> text != null)
                .limit(limit)
                .toList();
    }

    public String sanitizeText(String value) {
        if (value == null) {
            return null;
        }
        String cleaned = value.replaceAll("\\s+", " ").trim();
        return cleaned.isEmpty() ? null : cleaned;
    }

    public String normalizeTitle(String value) {
        return sanitizeText(value).toLowerCase().replaceAll("[^a-z0-9]+", " ").trim();
    }

    public boolean isLikelyBookTitle(String title) {
        String cleaned = sanitizeText(title);
        if (cleaned == null) {
            return false;
        }
        String normalized = cleaned.toLowerCase();
        return !normalized.contains("reading session")
                && !normalized.contains("reading habit")
                && !normalized.contains("momentum")
                && !normalized.contains("focus on")
                && !normalized.contains("choose ")
                && !normalized.contains("build ")
                && !normalized.contains("consistent ")
                && !normalized.contains("longer session")
                && cleaned.length() <= 120;
    }

    public boolean containsIgnoreCase(String source, String needle) {
        return source != null && needle != null && source.toLowerCase().contains(needle.toLowerCase());
    }

    public boolean isClassicLike(String genre, String title) {
        return containsIgnoreCase(genre, "classic")
                || containsIgnoreCase(genre, "historical")
                || containsIgnoreCase(genre, "literary")
                || containsIgnoreCase(title, "don quixote");
    }
}
