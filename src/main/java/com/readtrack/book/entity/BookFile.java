package com.readtrack.book.entity;

import com.readtrack.entity.BaseEntity;
import com.readtrack.user.entity.User;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "book_files")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BookFile extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "book_id", nullable = false)
    private Book book;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "uploaded_by", nullable = false)
    private User uploadedBy;

    @Column(nullable = false)
    private String originalFilename;

    @Column(nullable = false, length = 600)
    private String storagePath;

    @Column(length = 120)
    private String contentType;

    private Long fileSize;

    private Integer extractedPageCount;

    @Column(columnDefinition = "TEXT")
    private String extractedTextSample;
}
