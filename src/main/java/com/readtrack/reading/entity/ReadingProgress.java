package com.readtrack.reading.entity;

import com.readtrack.book.entity.Book;
import com.readtrack.entity.BaseEntity;
import com.readtrack.user.entity.User;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(
        name = "reading_progress",
        uniqueConstraints = @UniqueConstraint(name = "uk_progress_user_book", columnNames = {"user_id", "book_id"})
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReadingProgress extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "book_id", nullable = false)
    private Book book;

    @Column(nullable = false)
    private Integer pageNumber;

    private Integer paragraphNumber;

    private Integer lineNumber;

    @Column(name = "anchor_text", length = 1000)
    private String anchorText;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal completionPercentage;
}
