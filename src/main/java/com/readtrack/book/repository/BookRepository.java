package com.readtrack.book.repository;

import com.readtrack.book.entity.Book;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.UUID;

public interface BookRepository extends JpaRepository<Book, UUID> {

    Optional<Book> findByIsbn(String isbn);

    Page<Book> findByTitleContainingIgnoreCaseOrAuthorContainingIgnoreCase(String title, String author, Pageable pageable);

    @Query("""
        SELECT b FROM Book b
        JOIN UserBook ub ON ub.book.id = b.id
        WHERE ub.user.id = :userId
          AND (LOWER(b.title) LIKE LOWER(CONCAT('%', :query, '%')) OR LOWER(b.author) LIKE LOWER(CONCAT('%', :query, '%')))
        """)
    Page<Book> searchByUserId(UUID userId, String query, Pageable pageable);

    @Query("""
        SELECT b FROM Book b
        JOIN UserBook ub ON ub.book.id = b.id
        WHERE ub.user.id = :userId
        ORDER BY b.updatedAt DESC
        """)
    Page<Book> findAllByUserId(UUID userId, Pageable pageable);

    @Query("""
        SELECT b FROM Book b
        JOIN UserBook ub ON ub.book.id = b.id
        WHERE ub.user.id = :userId AND b.id = :bookId
        """)
    Optional<Book> findByUserIdAndBookId(UUID userId, UUID bookId);
}
