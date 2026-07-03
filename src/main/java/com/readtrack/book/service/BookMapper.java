package com.readtrack.book.service;

import com.readtrack.book.dto.response.BookResponse;
import com.readtrack.book.dto.response.UserBookResponse;
import com.readtrack.book.entity.Book;
import com.readtrack.book.entity.UserBook;
import org.springframework.stereotype.Component;

@Component
public class BookMapper {

    public BookResponse toResponse(Book book) {
        return new BookResponse(
                book.getId(),
                book.getTitle(),
                book.getAuthor(),
                book.getGenre(),
                book.getDescription(),
                book.getIsbn(),
                book.getPageCount(),
                book.getCoverImageUrl(),
                book.getPublishedYear(),
                book.getLanguage()
        );
    }

    public UserBookResponse toUserBookResponse(UserBook userBook) {
        return new UserBookResponse(
                userBook.getId(),
                toResponse(userBook.getBook()),
                userBook.getStatus(),
                userBook.getStartedAt(),
                userBook.getFinishedAt(),
                userBook.getRating(),
                userBook.isFavorite()
        );
    }
}
