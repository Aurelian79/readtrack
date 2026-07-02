package com.readtrack.book.repository;

import com.readtrack.book.entity.UserBook;
import com.readtrack.book.enums.ReadingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserBookRepository extends JpaRepository<UserBook, UUID> {

    @Query("""
    select ub
    from UserBook ub
    join fetch ub.book
    where ub.user.id = :userId
    order by ub.updatedAt desc
    """)
    List<UserBook> findByUserIdWithBook(UUID userId);

    Optional<UserBook> findByUserIdAndBookId(UUID userId, UUID bookId);

    long countByUserIdAndStatus(UUID userId, ReadingStatus status);

    @Query("""
        SELECT COUNT(ub) FROM UserBook ub
        WHERE ub.user.id = :userId
          AND ub.status = :status
          AND ub.finishedAt >= :start
          AND ub.finishedAt <= :end
        """)
    long countByUserIdAndStatusAndFinishedAtBetween(UUID userId, ReadingStatus status, LocalDateTime start, LocalDateTime end);

    long countByBookId(UUID bookId);

    void deleteByUserIdAndBookId(UUID userId, UUID bookId);
}
