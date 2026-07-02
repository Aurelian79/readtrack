package com.readtrack.ai.entity;

import com.readtrack.entity.BaseEntity;
import com.readtrack.user.entity.User;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "ai_insights")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiInsight extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, length = 60)
    private String type;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @Column(name = "insight_year")
    private Integer year;
}
