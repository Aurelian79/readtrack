package com.readtrack.book.dto.response;

import java.util.UUID;

public record BookFileResponse(
        UUID fileId,
        String originalFilename,
        String contentType,
        Long fileSize
) {
}
