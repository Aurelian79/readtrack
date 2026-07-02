package com.readtrack.ai.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.readtrack.ai.dto.InsightResponse;
import com.readtrack.ai.dto.RecommendationResponse;
import com.readtrack.ai.dto.ReadingProfileResponse;
import com.readtrack.ai.dto.SummaryRequest;
import com.readtrack.ai.dto.SummaryResponse;
import com.readtrack.ai.entity.AiInsight;
import com.readtrack.ai.repository.AiInsightRepository;
import com.readtrack.book.entity.UserBook;
import com.readtrack.book.enums.ReadingStatus;
import com.readtrack.book.repository.UserBookRepository;
import com.readtrack.user.entity.User;
import com.readtrack.user.service.UserService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class AiService {

    private static final ObjectMapper OBJECT_MAPPER = JsonMapper.builder().findAndAddModules().build();

    private static final String INSIGHT_SYSTEM_PROMPT = """
            You are ReadTrack AI, a reading coach embedded in a personal reading tracker.
            Analyze the user's reading data and respond with practical, encouraging, specific guidance.
            Do not merely restate visible dashboard stats.
            Include at least one forward-looking inference, prediction, or pattern the user would not calculate instantly themselves.
            Return valid JSON only.
            """;

    private static final String RECOMMENDATION_SYSTEM_PROMPT = """
            You are ReadTrack AI, an assistant that recommends books a reader should pick next.
            Recommend actual books only, never habits, reading advice, routines, or strategies.
            Never recommend a book that is currently being read.
            Avoid recommending books the user has already completed or abandoned.
            Prefer recommending books that are already in the user's library when valid candidates exist.
            If the library is too small or unsuitable, recommend closely related books based on what the user has read and is currently reading.
            Use reading status, ratings, favorites, recent progress, session patterns, genre signals, and book-to-book similarity.
            Give specific reasons tied to the data. Avoid generic filler.
            Return valid JSON only.
            """;

    private static final String SUMMARY_SYSTEM_PROMPT = """
            You are ReadTrack AI, a reading analyst.
            Build a rich reading profile from the user's library, reading progress, sessions, and goals.
            Be specific about taste, pace, current focus, and realistic next directions.
            Mention genres they already lean toward and adjacent genres they could try next.
            Make the output feel insightful, warm, and concrete rather than generic.
            Return valid JSON only.
            """;

    private final AiInsightRepository aiInsightRepository;
    private final UserBookRepository userBookRepository;
    private final UserService userService;
    private final AiPromptContextService contextService;
    private final SpringAiGateway springAiGateway;
    private final AiResponseSanitizer sanitizer;
    private final FallbackInsightService fallbackInsightService;
    private final FallbackRecommendationService fallbackRecommendationService;
    private final ReadingProfileAnalyzer readingProfileAnalyzer;

    public InsightResponse insights(Integer year) {
        User user = userService.currentUser();
        int selectedYear = year == null ? LocalDate.now().getYear() : year;

        InsightResponse response = springAiGateway.isAvailable()
                ? generateInsightsWithAi(selectedYear)
                : fallbackInsightService.generate(selectedYear);

        aiInsightRepository.save(AiInsight.builder()
                .user(user)
                .type("INSIGHTS")
                .content(String.join("\n", response.insights()))
                .year(selectedYear)
                .build());

        return response;
    }

    public RecommendationResponse recommendations() {
        return springAiGateway.isAvailable()
                ? generateRecommendationsWithAi()
                : fallbackRecommendationService.generate();
    }

    public SummaryResponse summarize(SummaryRequest request) {
        return springAiGateway.isAvailable()
                ? generateSummaryWithAi(request)
                : generateFallbackSummary(request);
    }

    public ReadingProfileResponse profile() {
        return readingProfileAnalyzer.analyze();
    }

    private InsightResponse generateInsightsWithAi(int year) {
        try {
            AiPromptContextService.ReaderAiContext context = contextService.buildReaderContext(year);
            AiInsightPayload payload = springAiGateway.generate(
                    INSIGHT_SYSTEM_PROMPT,
                    buildReaderContextPrompt(context),
                    AiInsightPayload.class
            );

            List<String> insights = sanitizer.sanitizeInsights(payload.insights());
            return insights.isEmpty() ? fallbackInsightService.generate(year) : new InsightResponse(insights);
        } catch (RuntimeException ex) {
            log.warn("AI insight generation failed, using fallback: {}", ex.getMessage());
            return fallbackInsightService.generate(year);
        }
    }

    private RecommendationResponse generateRecommendationsWithAi() {
        try {
            AiPromptContextService.ReaderAiContext context = contextService.buildReaderContext(LocalDate.now().getYear());
            AiRecommendationPayload payload = springAiGateway.generate(
                    RECOMMENDATION_SYSTEM_PROMPT,
                    buildRecommendationPrompt(context),
                    AiRecommendationPayload.class
            );

            var excludedTitles = sanitizer.excludedRecommendationTitles(context);
            var recommendations = sanitizer.sanitizeRecommendations(payload.recommendations(), excludedTitles);
            return recommendations.isEmpty() ? fallbackRecommendationService.generate() : new RecommendationResponse(recommendations);
        } catch (RuntimeException ex) {
            log.warn("AI recommendation generation failed, using fallback: {}", ex.getMessage());
            return fallbackRecommendationService.generate();
        }
    }

    private SummaryResponse generateSummaryWithAi(SummaryRequest request) {
        try {
            AiPromptContextService.LibrarySummaryContext context = contextService.buildLibrarySummaryContext(request == null ? null : request.text());
            AiSummaryPayload payload = springAiGateway.generate(
                    SUMMARY_SYSTEM_PROMPT,
                    buildSummaryPrompt(context),
                    AiSummaryPayload.class
            );

            SummaryResponse summary = sanitizer.sanitizeSummary(payload);
            return summary == null ? generateFallbackSummary(request) : summary;
        } catch (RuntimeException ex) {
            log.warn("AI summary generation failed, using fallback: {}", ex.getMessage());
            return generateFallbackSummary(request);
        }
    }

    private String buildReaderContextPrompt(AiPromptContextService.ReaderAiContext context) {
        return """
                Generate 3 to 5 concrete insights.
                At least one insight must be predictive, such as finish-time, pacing change, or what will happen if the current habit continues.
                At least one insight must explain a taste or shelf pattern, not just a stat.

                Use this reader context:
                %s
                """.formatted(toJson(context));
    }

    private String buildRecommendationPrompt(AiPromptContextService.ReaderAiContext context) {
        return """
                Recommend up to 4 next actions.
                Recommend up to 4 next books.
                Do not recommend habits or behavioral advice.
                Prefer unfinished books from the user's library first.
                If there are not enough good library candidates, recommend books adjacent to the user's reading taste and current reads.

                Return a JSON object with a single key "recommendations" containing an array.
                For each recommendation in the array return:
                - title
                - author
                - genre
                - reason
                - recommendationType (must always be BOOK)
                - confidence (0 to 100)

                Example format:
                {"recommendations": [{"title": "...", "author": "...", "genre": "...", "reason": "...", "recommendationType": "BOOK", "confidence": 90}]}

                Reader context:
                %s
                """.formatted(toJson(context));
    }

    private String buildSummaryPrompt(AiPromptContextService.LibrarySummaryContext context) {
        return """
                Build a complete AI reading summary for this user.
                Include:
                - overview: 2 to 4 sentences
                - readingTaste: 3 to 5 bullets
                - readingPattern: 3 to 5 bullets
                - genresToTry: 3 to 5 bullets
                - nextSteps: 3 to 5 bullets

                If a focus is provided, prioritize it while still grounding the answer in the shelf details.

                Library summary context:
                %s
                """.formatted(toJson(context));
    }

    private SummaryResponse generateFallbackSummary(SummaryRequest request) {
        List<UserBook> library = userBookRepository.findByUserIdWithBook(userService.currentUser().getId());
        long completed = library.stream().filter(item -> item.getStatus() == ReadingStatus.COMPLETED).count();
        long active = library.stream().filter(item -> item.getStatus() == ReadingStatus.READING).count();

        List<String> taste = library.stream()
                .map(item -> item.getBook().getGenre())
                .filter(genre -> genre != null && !genre.isBlank())
                .distinct()
                .limit(4)
                .map(genre -> "You already show interest in " + genre + ".")
                .toList();

        return new SummaryResponse(
                "Your shelf currently holds %d books, with %d completed and %d actively in progress. ReadTrack is starting to form a picture of your reading taste from the books you keep, the sessions you log, and the pace you sustain."
                        .formatted(library.size(), completed, active),
                taste.isEmpty() ? List.of("Add genre metadata or more books to sharpen your taste profile.") : taste,
                List.of(
                        active > 0 ? "You currently have active reading momentum on at least one book." : "You do not have an active reading book right now.",
                        "More logged sessions will make the AI reading pattern sharper and more personal."
                ),
                List.of(
                        "Try one adjacent genre to your current favorites to widen your shelf without losing momentum.",
                        "Mix one familiar book with one exploratory pick so your taste profile grows in a balanced way."
                ),
                List.of(
                        "Keep logging short sessions consistently so the AI can distinguish interest from intent.",
                        "Rate finished books to teach the recommender what genuinely worked for you."
                )
        );
    }

    private String toJson(Object value) {
        try {
            return OBJECT_MAPPER.writerWithDefaultPrettyPrinter().writeValueAsString(value);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Unable to serialize AI prompt context", ex);
        }
    }

    record AiInsightPayload(String profileName, String description, List<String> insights) {
    }

    record AiRecommendationPayload(List<com.readtrack.ai.dto.RecommendationItemResponse> recommendations) {
    }

    record AiSummaryPayload(
            String overview,
            List<String> readingTaste,

           List<String> readingPattern,
            List<String> genresToTry,
            List<String> nextSteps
    ) {
    }
}
