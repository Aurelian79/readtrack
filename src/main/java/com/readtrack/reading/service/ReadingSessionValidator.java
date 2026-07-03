package com.readtrack.reading.service;

import com.readtrack.book.entity.Book;
import org.springframework.stereotype.Component;

@Component
public class ReadingSessionValidator {

    public void validatePageNumber(Integer pageNumber, Book book) {
        if (pageNumber == null) {
            return;
        }
        if (pageNumber < 1) {
            throw new IllegalArgumentException("Page number must be at least 1");
        }
        if (book.getPageCount() != null && pageNumber > book.getPageCount()) {
            throw new IllegalArgumentException("Page number exceeds total pages in the book");
        }
    }

    public void validatePageRange(Integer pageStart, Integer pageEnd) {
        if (pageStart != null && pageEnd != null && pageEnd < pageStart) {
            throw new IllegalArgumentException("pageEnd must be >= pageStart");
        }
    }
}
