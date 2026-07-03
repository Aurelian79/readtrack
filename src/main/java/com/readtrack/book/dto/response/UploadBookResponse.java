package com.readtrack.book.dto.response;

import java.util.UUID;

public record UploadBookResponse(
        UUID bookId,
        UUID fileId,
        String title,
        String author,
        Integer pageCount,
        String readerUrl
) {
}
