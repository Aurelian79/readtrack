package com.readtrack.book.service;

import com.readtrack.book.dto.request.BookRequest;
import com.readtrack.book.dto.response.BookResponse;
import com.readtrack.book.dto.PdfMetadata;
import com.readtrack.book.dto.request.UploadBookRequest;
import com.readtrack.book.dto.response.UploadBookResponse;
import com.readtrack.book.dto.response.UserBookResponse;
import com.readtrack.book.dto.request.UserBookUpdateRequest;
import com.readtrack.book.entity.Book;
import com.readtrack.book.entity.BookFile;
import com.readtrack.book.entity.UserBook;
import com.readtrack.book.enums.ReadingStatus;
import com.readtrack.book.repository.BookFileRepository;
import com.readtrack.book.repository.BookRepository;
import com.readtrack.book.repository.UserBookRepository;
import com.readtrack.common.exception.ResourceNotFoundException;
import com.readtrack.common.util.StringUtil;
import com.readtrack.reading.repository.ReadingProgressRepository;
import com.readtrack.reading.repository.ReadingSessionRepository;
import com.readtrack.user.entity.User;
import com.readtrack.user.service.UserService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class BookService {

    private final BookRepository bookRepository;
    private final BookFileRepository bookFileRepository;
    private final UserBookRepository userBookRepository;
    private final PdfMetadataService pdfMetadataService;
    private final UserService userService;
    private final ReadingProgressRepository readingProgressRepository;
    private final ReadingSessionRepository readingSessionRepository;
    private final BookStorageService bookStorageService;
    private final BookMapper bookMapper;

    public UploadBookResponse upload(MultipartFile file, UploadBookRequest request) {
        if (file.isEmpty()) {
            throw new IllegalArgumentException("Upload file is empty");
        }

        String sanitizedName = bookStorageService.sanitizeFilename(file.getOriginalFilename());
        bookStorageService.validateUpload(file, sanitizedName);

        User user = userService.currentUser();
        Path storagePath = null;
        try {
            storagePath = bookStorageService.store(file, sanitizedName);
            PdfMetadata metadata = pdfMetadataService.extract(storagePath);
            Book book = createUploadedBook(request, metadata);

            BookFile bookFile = bookFileRepository.save(BookFile.builder()
                    .book(book)
                    .uploadedBy(user)
                    .originalFilename(sanitizedName)
                    .storagePath(storagePath.toString())
                    .contentType("application/pdf")
                    .fileSize(file.getSize())
                    .extractedPageCount(metadata.pageCount())
                    .extractedTextSample(metadata.textSample())
                    .build());

            ensureUserBook(user, book, ReadingStatus.READING);
            return new UploadBookResponse(book.getId(), bookFile.getId(), book.getTitle(), book.getAuthor(), book.getPageCount(), "/api/books/" + book.getId() + "/content");
        } catch (RuntimeException ex) {
            if (storagePath != null) {
                bookStorageService.deleteFile(storagePath);
            }
            throw ex;
        }
    }

    private Book createUploadedBook(UploadBookRequest request, PdfMetadata metadata) {
        String resolvedTitle = StringUtil.blankToNull(request.getTitle());
        if (resolvedTitle == null) {
            resolvedTitle = metadata.title();
        }

        String resolvedAuthor = StringUtil.blankToNull(request.getAuthor());
        if (resolvedAuthor == null) {
            resolvedAuthor = metadata.author();
        }

        if (resolvedTitle == null || resolvedTitle.isBlank()) {
            throw new IllegalArgumentException("Title is required.");
        }
        if (resolvedAuthor == null || resolvedAuthor.isBlank()) {
            throw new IllegalArgumentException("Author is required.");
        }

        return bookRepository.save(Book.builder()
                .title(resolvedTitle.trim())
                .author(resolvedAuthor)
                .genre(null)
                .description(StringUtil.blankToNull(request.getDescription()))
                .isbn(null)
                .pageCount(metadata.pageCount())
                .coverImageUrl(null)
                .publishedYear(null)
                .language(null)
                .build());
    }

    private UserBook ensureUserBook(User user, Book book, ReadingStatus status) {
        return userBookRepository.findByUserIdAndBookId(user.getId(), book.getId())
                .orElseGet(() -> userBookRepository.save(UserBook.builder()
                        .user(user)
                        .book(book)
                        .status(status)
                        .startedAt(status == ReadingStatus.READING ? LocalDateTime.now() : null)
                        .favorite(false)
                        .build()));
    }




    public Page<BookResponse> myLibrarySearch(String query, Pageable pageable) {
        User user = userService.currentUser();
        if (pageable == null) {
            pageable = PageRequest.of(0, 20);
        }
        Page<Book> books = query == null || query.isBlank()
                ? bookRepository.findAllByUserId(user.getId(), pageable)
                : bookRepository.searchByUserId(user.getId(), query, pageable);
        return books.map(bookMapper::toResponse);
    }

    public Book findOwnedBook(UUID bookId) {
        User user = userService.currentUser();
        return bookRepository.findByUserIdAndBookId(user.getId(), bookId)
                .orElseThrow(() -> new ResourceNotFoundException("Book not found"));
    }

    public BookResponse getOwnedBook(UUID bookId) {
        return bookMapper.toResponse(findOwnedBook(bookId));
    }

    public UserBookResponse updateMyBook(UUID bookId, UserBookUpdateRequest request) {
        findBook(bookId);
        UserBook userBook = userBookRepository.findByUserIdAndBookId(userService.currentUser().getId(), bookId)
                .orElseThrow(() -> new ResourceNotFoundException("Book not found in your library"));

        if (request.status() != null) {
            userBook.setStatus(request.status());
            if (request.status() == ReadingStatus.READING && userBook.getStartedAt() == null) {
                userBook.setStartedAt(LocalDateTime.now());
            }
            if (request.status() == ReadingStatus.COMPLETED && userBook.getFinishedAt() == null) {
                userBook.setFinishedAt(LocalDateTime.now());
            }
        }
        if (request.rating() != null) {
            userBook.setRating(request.rating());
        }
        if (request.favorite() != null) {
            userBook.setFavorite(request.favorite());
        }

        return bookMapper.toUserBookResponse(userBook);
    }

    public Book findBook(UUID bookId) {
        return bookRepository.findById(bookId)
                .orElseThrow(() -> new ResourceNotFoundException("Book not found"));
    }

    public BookResponse updateBookDetails(UUID bookId, BookRequest request) {
        Book book = findOwnedBook(bookId);
        String normalizedIsbn = normalizeProvidedIsbn(request.isbn());

        if (normalizedIsbn != null) {
            bookRepository.findByIsbn(normalizedIsbn)
                    .filter(existing -> !existing.getId().equals(bookId))
                    .ifPresent(existing -> {
                        throw new IllegalArgumentException("ISBN already belongs to another book");
                    });
        }

        book.setTitle(request.title().trim());
        book.setAuthor(StringUtil.blankToNull(request.author()));
        book.setGenre(StringUtil.blankToNull(request.genre()));
        book.setDescription(StringUtil.blankToNull(request.description()));
        book.setIsbn(normalizedIsbn);
        book.setPageCount(request.pageCount());
        book.setCoverImageUrl(StringUtil.blankToNull(request.coverImageUrl()));
        book.setPublishedYear(request.publishedYear());
        book.setLanguage(StringUtil.blankToNull(request.language()));
        return bookMapper.toResponse(bookRepository.save(book));
    }

    public BookFile getOwnedFile(UUID bookId) {
        findOwnedBook(bookId);
        return bookFileRepository.findFirstByBookIdOrderByCreatedAtDesc(bookId)
                .orElseThrow(() -> new ResourceNotFoundException("Book file not found"));
    }

    public List<UserBookResponse> myLibrary() {
        User user = userService.currentUser();
        return userBookRepository.findByUserIdWithBook(user.getId()).stream()
                .map(bookMapper::toUserBookResponse)
                .toList();
    }

    public void deleteMyBook(UUID bookId) {
        User user = userService.currentUser();
        if (userBookRepository.findByUserIdAndBookId(user.getId(), bookId).isEmpty()) {
            throw new ResourceNotFoundException("Book not found in your library");
        }
        readingSessionRepository.deleteByUserIdAndBookId(user.getId(), bookId);
        readingProgressRepository.deleteByUserIdAndBookId(user.getId(), bookId);
        userBookRepository.deleteByUserIdAndBookId(user.getId(), bookId);

        if (userBookRepository.countByBookId(bookId) == 0) {
            deleteBookAndFile(bookId);
        }
    }


    private void deleteBookAndFile(UUID bookId) {
        BookFile file = bookFileRepository.findFirstByBookIdOrderByCreatedAtDesc(bookId).orElse(null);
        if (file != null) {
            try {
                Files.deleteIfExists(Path.of(file.getStoragePath()));
            } catch (IOException e) {
                bookStorageService.deleteFile(Path.of(file.getStoragePath()));
            }
            bookFileRepository.delete(file);
        }
        bookRepository.deleteById(bookId);
    }



    private String normalizeProvidedIsbn(String isbn) {
        if (isbn == null || isbn.isBlank()) {
            return null;
        }
        String normalized = isbn.replaceAll("[\\s-]", "").trim();
        if (!normalized.matches("\\d{13}|\\d{9}[\\dXx]")) {
            throw new IllegalArgumentException("ISBN must be ISBN-10 or ISBN-13");
        }
        return normalized.toUpperCase();
    }
}
