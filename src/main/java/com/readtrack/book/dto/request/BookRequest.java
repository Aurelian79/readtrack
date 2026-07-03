package com.readtrack.book.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record BookRequest(
        @NotBlank @Size(max = 255) String title,
        @Size(max = 255) String author,
        @Size(max = 100) String genre,
        @Size(max = 10000) String description,
        @Size(max = 40) String isbn,
        @Min(1) Integer pageCount,
        @Size(max = 500) String coverImageUrl,
        @Min(0) @Max(3000) Integer publishedYear,
        @Size(max = 30) String language
) {
}
