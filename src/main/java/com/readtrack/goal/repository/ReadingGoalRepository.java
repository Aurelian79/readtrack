package com.readtrack.goal.repository;

import com.readtrack.goal.entity.ReadingGoal;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ReadingGoalRepository extends JpaRepository<ReadingGoal, UUID> {

    Optional<ReadingGoal> findByUserIdAndYear(UUID userId, Integer year);
}
