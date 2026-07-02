package com.readtrack.goal.service;

import com.readtrack.book.enums.ReadingStatus;
import com.readtrack.book.repository.UserBookRepository;
import com.readtrack.goal.dto.GoalRequest;
import com.readtrack.goal.dto.GoalResponse;
import com.readtrack.goal.entity.ReadingGoal;
import com.readtrack.goal.repository.ReadingGoalRepository;
import com.readtrack.reading.repository.ReadingSessionRepository;
import com.readtrack.user.entity.User;
import com.readtrack.user.service.UserService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Transactional
public class GoalService {

    private final ReadingGoalRepository goalRepository;
    private final ReadingSessionRepository sessionRepository;
    private final UserBookRepository userBookRepository;
    private final UserService userService;

    public GoalResponse upsert(Integer year, GoalRequest request) {
        User user = userService.currentUser();
        ReadingGoal goal = goalRepository.findByUserIdAndYear(user.getId(), year)
                .orElseGet(() -> newGoal(user, year));

        goal.setTargetBooks(request.targetBooks() == null ? goal.getTargetBooks() : request.targetBooks());
        goal.setTargetPages(request.targetPages() == null ? goal.getTargetPages() : request.targetPages());
        goal.setTargetMinutes(request.targetMinutes() == null ? goal.getTargetMinutes() : request.targetMinutes());
        return toResponse(goalRepository.save(goal));
    }

    public GoalResponse get(Integer year) {
        User user = userService.currentUser();
        ReadingGoal goal = goalRepository.findByUserIdAndYear(user.getId(), year)
                .orElseGet(() -> newGoal(user, year));
        return toResponse(goal);
    }

    private GoalResponse toResponse(ReadingGoal goal) {
        LocalDateTime start = LocalDate.of(goal.getYear(), 1, 1).atStartOfDay();
        LocalDateTime end = LocalDate.of(goal.getYear(), 12, 31).atTime(23, 59, 59);
        long pages = sessionRepository.sumPages(goal.getUser().getId(), start, end);
        long minutes = sessionRepository.sumMinutes(goal.getUser().getId(), start, end);

        // Count books completed within the target year (by finishedAt)
        long completed = userBookRepository.countByUserIdAndStatusAndFinishedAtBetween(
                goal.getUser().getId(),
                ReadingStatus.COMPLETED,
                start,
                end
        );

        return new GoalResponse(
                goal.getId(),
                goal.getYear(),
                goal.getTargetBooks(),
                goal.getTargetPages(),
                goal.getTargetMinutes(),
                completed,
                pages,
                minutes,
                percent(completed, goal.getTargetBooks()),
                percent(pages, goal.getTargetPages()),
                percent(minutes, goal.getTargetMinutes())
        );
    }

    private double percent(long value, int target) {
        return target <= 0 ? 0 : Math.min(100, (value * 100.0) / target);
    }

    private ReadingGoal newGoal(User user, Integer year) {
        return ReadingGoal.builder()
                .user(user)
                .year(year)
                .targetBooks(0)
                .targetPages(0)
                .targetMinutes(0)
                .build();
    }
}
