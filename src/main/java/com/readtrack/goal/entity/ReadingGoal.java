package com.readtrack.goal.entity;

import com.readtrack.entity.BaseEntity;
import com.readtrack.user.entity.User;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(
        name = "reading_goals",
        uniqueConstraints = @UniqueConstraint(name = "uk_goals_user_year", columnNames = {"user_id", "goal_year"})
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReadingGoal extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "goal_year", nullable = false)
    private Integer year;

    @Column(nullable = false)
    private Integer targetBooks;

    @Column(nullable = false)
    private Integer targetPages;

    @Column(nullable = false)
    private Integer targetMinutes;
}
