package com.readtrack.book.repository;

import com.readtrack.book.entity.BookFile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BookFileRepository extends JpaRepository<BookFile, UUID> {

    Optional<BookFile> findFirstByBookIdOrderByCreatedAtDesc(UUID bookId);

    List<BookFile> findByBookIdIn(List<UUID> bookIds);

    void deleteByBookId(UUID bookId);
}
