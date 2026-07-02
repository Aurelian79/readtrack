package com.readtrack.book.dto;

public record PdfMetadata(
        String title,
        String author,
        Integer pageCount,
        String textSample
) {
}
