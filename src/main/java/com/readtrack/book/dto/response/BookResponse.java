package com.readtrack.book.dto.response;

import java.util.UUID;

public record BookResponse(
        UUID id,
        String title,
        String author,
        String genre,
        String description,
        String isbn,
        Integer pageCount,
        String coverImageUrl,
        Integer publishedYear,
        String language
) {
}
