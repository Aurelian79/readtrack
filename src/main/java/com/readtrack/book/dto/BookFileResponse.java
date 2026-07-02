package com.readtrack.book.dto;

import java.util.UUID;

public record BookFileResponse(
        UUID fileId,
        String originalFilename,
        String contentType,
        Long fileSize
) {
}
