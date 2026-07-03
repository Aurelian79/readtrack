package com.readtrack.book.controller;

import com.readtrack.book.dto.request.BookRequest;
import com.readtrack.book.dto.request.UploadBookRequest;
import com.readtrack.book.dto.request.UserBookUpdateRequest;
import com.readtrack.book.dto.response.BookResponse;
import com.readtrack.book.dto.response.UploadBookResponse;
import com.readtrack.book.dto.response.UserBookResponse;
import com.readtrack.book.service.BookService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

@RestController
@RequestMapping("/api/books")
@RequiredArgsConstructor
public class BookController {

    private static final Pattern SAFE_FILENAME = Pattern.compile("[^a-zA-Z0-9._\\-()\\[\\] ]");

    private final BookService bookService;

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<UploadBookResponse> upload(
            @RequestPart("file") MultipartFile file,
            @Valid @ModelAttribute UploadBookRequest request
    ) {
        return ResponseEntity.ok(bookService.upload(file, request));
    }

    @GetMapping
    public ResponseEntity<Page<BookResponse>> search(@RequestParam(required = false) String q, Pageable pageable) {
        return ResponseEntity.ok(bookService.myLibrarySearch(q, pageable));
    }

    @GetMapping("/{bookId}")
    public ResponseEntity<BookResponse> get(@PathVariable UUID bookId) {
        return ResponseEntity.ok(bookService.getOwnedBook(bookId));
    }

    @PutMapping("/{bookId}")
    public ResponseEntity<BookResponse> updateBookDetails(
            @PathVariable UUID bookId,
            @Valid @RequestBody BookRequest request
    ) {
        return ResponseEntity.ok(bookService.updateBookDetails(bookId, request));
    }

    @GetMapping("/{bookId}/content")
    public ResponseEntity<Resource> content(@PathVariable UUID bookId) throws Exception {
        var bookFile = bookService.getOwnedFile(bookId);
        Path path = Path.of(bookFile.getStoragePath());
        Resource resource = new org.springframework.core.io.UrlResource(path.toUri());

        if (!resource.exists()) {
            throw new IllegalStateException("Stored file not found");
        }

        String safeFilename =  SAFE_FILENAME.matcher(bookFile.getOriginalFilename()).replaceAll("_");
        String encodedFilename = URLEncoder.encode(safeFilename, StandardCharsets.UTF_8).replace("+", "%20");

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + safeFilename + "\"; filename*=UTF-8''" + encodedFilename)
                .contentType(MediaType.APPLICATION_PDF)
                .body(resource);
    }

    @GetMapping("/me")
    public ResponseEntity<List<UserBookResponse>> myLibrary() {
        return ResponseEntity.ok(bookService.myLibrary());
    }

    @PatchMapping("/{bookId}/me")
    public ResponseEntity<UserBookResponse> updateUserBookState(
            @PathVariable UUID bookId,
            @Valid @RequestBody UserBookUpdateRequest request
    ) {
        return ResponseEntity.ok(bookService.updateMyBook(bookId, request));
    }

    @DeleteMapping("/{bookId}/me")
    public ResponseEntity<Void> deleteMyBook(@PathVariable UUID bookId) {
        bookService.deleteMyBook(bookId);
        return ResponseEntity.noContent().build();
    }
}
