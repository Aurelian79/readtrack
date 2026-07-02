package com.readtrack.book.entity;

import com.readtrack.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "books")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Book extends BaseEntity {

    @Column(nullable = false, length = 255)
    private String title;

    @Column(length = 255)
    private String author;

    @Column(length = 100)
    private String genre;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(unique = true, length = 40)
    private String isbn;

    private Integer pageCount;

    @Column(length = 500)
    private String coverImageUrl;

    private Integer publishedYear;

    @Column(length = 30)
    private String language;
}
