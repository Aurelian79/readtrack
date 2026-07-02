package com.readtrack.reading.entity;

import com.readtrack.book.entity.Book;
import com.readtrack.entity.BaseEntity;
import com.readtrack.user.entity.User;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "reading_sessions")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReadingSession extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "book_id", nullable = false)
    private Book book;

    @Column(nullable = false)
    private LocalDateTime startedAt;

    @Column(nullable = false)
    private LocalDateTime endedAt;

    @Column(nullable = false)
    private Integer durationMinutes;

    @Column(nullable = false)
    private Integer pagesRead;

    @Column(name = "active_seconds", nullable = false)
    private Long activeSeconds;

    private Integer pageStart;

    private Integer pageEnd;

    @Column(name = "current_page")
    private Integer currentPage;

    @Column(name = "last_event_at")
    private LocalDateTime lastEventAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ReadingSessionStatus status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ReadingSource source;
}
