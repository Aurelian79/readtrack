package com.readtrack.reading.repository;

import com.readtrack.reading.entity.ReadingProgress;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ReadingProgressRepository extends JpaRepository<ReadingProgress, UUID> {

    Optional<ReadingProgress> findByUserIdAndBookId(UUID userId, UUID bookId);

    List<ReadingProgress> findByUserIdAndBookIdIn(UUID userId, List<UUID> bookIds);

    void deleteByUserIdAndBookId(UUID userId, UUID bookId);
}
