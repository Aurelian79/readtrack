package com.readtrack.reading.repository;

import com.readtrack.reading.entity.ReadingSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public interface ReadingSessionRepository extends JpaRepository<ReadingSession, UUID> {

    List<ReadingSession> findByUserIdOrderByStartedAtDesc(UUID userId);

    List<ReadingSession> findByUserIdAndStatusOrderByStartedAtDesc(UUID userId, com.readtrack.reading.entity.ReadingSessionStatus status);

    java.util.Optional<ReadingSession> findByIdAndUserId(UUID id, UUID userId);

    java.util.Optional<ReadingSession> findFirstByUserIdAndBookIdAndStatusOrderByStartedAtDesc(UUID userId, UUID bookId, com.readtrack.reading.entity.ReadingSessionStatus status);

    void deleteByUserIdAndBookId(UUID userId, UUID bookId);

    List<ReadingSession> findByUserIdAndStartedAtBetweenOrderByStartedAtAsc(
            UUID userId,
            LocalDateTime start,
            LocalDateTime end
    );

    @Query("""
            select coalesce(sum(s.durationMinutes), 0)
            from ReadingSession s
            where s.user.id = :userId and s.startedAt between :start and :end
            """)
    long sumMinutes(@Param("userId") UUID userId, @Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("""
            select coalesce(sum(s.activeSeconds), 0)
            from ReadingSession s
            where s.user.id = :userId and s.startedAt between :start and :end
            """)
    long sumActiveSeconds(@Param("userId") UUID userId, @Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("""
            select coalesce(sum(s.pagesRead), 0)
            from ReadingSession s
            where s.user.id = :userId and s.startedAt between :start and :end
            """)
    long sumPages(@Param("userId") UUID userId, @Param("start") LocalDateTime start, @Param("end") LocalDateTime end);
}
