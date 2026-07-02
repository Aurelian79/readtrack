package com.readtrack.reading.service;

import com.readtrack.book.entity.Book;
import com.readtrack.book.service.BookService;
import com.readtrack.common.exception.ResourceNotFoundException;
import com.readtrack.reading.dto.ProgressResponse;
import com.readtrack.reading.dto.ProgressUpdateRequest;
import com.readtrack.reading.entity.ReadingProgress;
import com.readtrack.reading.repository.ReadingProgressRepository;
import com.readtrack.user.entity.User;
import com.readtrack.user.service.UserService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class ReadingProgressService {

    private final ReadingProgressRepository progressRepository;
    private final BookService bookService;
    private final UserService userService;

    public ProgressResponse update(UUID bookId, ProgressUpdateRequest request) {
        User user = userService.currentUser();
        Book book = bookService.findOwnedBook(bookId);

        if (request.pageNumber() < 1 || (book.getPageCount() != null && request.pageNumber() > book.getPageCount())) {
            throw new IllegalArgumentException("Invalid page number");
        }

        BigDecimal completion = request.completionPercentage() == null
                ? calculateCompletion(request.pageNumber(), book.getPageCount())
                : request.completionPercentage();

        ReadingProgress progress = progressRepository.findByUserIdAndBookId(user.getId(), bookId)
                .orElseGet(() -> ReadingProgress.builder()
                        .user(user)
                        .book(book)
                .build());

        progress.setPageNumber(request.pageNumber());
        progress.setParagraphNumber(request.paragraphNumber());
        progress.setLineNumber(request.lineNumber());
        progress.setAnchorText(normalizeAnchor(request.anchorText()));
        progress.setCompletionPercentage(completion);
        return toResponse(progressRepository.save(progress));
    }

    public ProgressResponse get(UUID bookId) {
        User user = userService.currentUser();
        bookService.findOwnedBook(bookId);
        return progressRepository.findByUserIdAndBookId(user.getId(), bookId)
                .map(this::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Reading progress not found"));
    }

    private ProgressResponse toResponse(ReadingProgress progress) {
        return new ProgressResponse(
                progress.getBook().getId(),
                progress.getPageNumber(),
                progress.getParagraphNumber(),
                progress.getLineNumber(),
                progress.getAnchorText(),
                progress.getCompletionPercentage()
        );
    }

    private String normalizeAnchor(String anchorText) {
        if (anchorText == null || anchorText.isBlank()) {
            return null;
        }
        String cleaned = anchorText.replaceAll("\\s+", " ").trim();
        return cleaned.length() > 1000 ? cleaned.substring(0, 1000) : cleaned;
    }

    private BigDecimal calculateCompletion(Integer pageNumber, Integer pageCount) {
        if (pageCount == null || pageCount <= 0) {
            return BigDecimal.ZERO;
        }
        return BigDecimal.valueOf(pageNumber)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(pageCount), 2, RoundingMode.HALF_UP)
                .min(BigDecimal.valueOf(100));
    }
}
