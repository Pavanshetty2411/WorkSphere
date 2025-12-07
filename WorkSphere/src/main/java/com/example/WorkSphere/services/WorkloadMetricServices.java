package com.example.WorkSphere.services;

import com.example.WorkSphere.model.DailyRoutine;
import com.example.WorkSphere.model.RoutineItem;
import com.example.WorkSphere.model.User;
import com.example.WorkSphere.model.WorkLoadstatsdto;
import com.example.WorkSphere.repositories.CalendarEventRepository;
import com.example.WorkSphere.repositories.DailyRoutineRepository;
import com.example.WorkSphere.repositories.EmailRepository;
import com.example.WorkSphere.repositories.PersistentTaskRepository; // --- ADD IMPORT ---
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class WorkloadMetricServices {

    @Autowired private EmailRepository emailRepository;
    @Autowired private CalendarEventRepository calendarEventRepository;
    @Autowired private DailyRoutineRepository dailyRoutineRepository;
    @Autowired private PersistentTaskRepository persistentTaskRepository; // --- ADD INJECTION ---

    public WorkLoadstatsdto calculateWorkloadStats(User user, String period) {
        LocalDate today = LocalDate.now();
        LocalDate startDate;
        LocalDate endDate;

        if ("weekly".equalsIgnoreCase(period)) {
            startDate = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            endDate = today.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY));
        } else { // Default to daily
            startDate = today;
            endDate = today;
        }
        LocalDateTime startDateTime = startDate.atStartOfDay();
        LocalDateTime endDateTime = endDate.atTime(LocalTime.MAX);

        long totalEmailsReceived = emailRepository.countByOwnerAndReceivedTimestampBetween(user, startDateTime, endDateTime);
        var events = calendarEventRepository.findAllByOwnerAndStartTimeBetween(user, startDateTime, endDateTime);
        long meetingsAttended = events.size();
        long meetingsScheduled = events.stream()
            .filter(event -> !event.isAutoScheduled())
            .count();

        // --- MODIFIED LOGIC ---
        // We no longer count completed items from the routine, as this could be a double-count.
        // Instead, we get the count directly from the master task repository.
        long tasksCompleted = persistentTaskRepository.countByOwnerAndProgressAndCompletedDateBetween(user, 100, startDate, endDate);
        // --- END MODIFIED LOGIC ---

        // --- NEW, MORE IMPACTFUL SCORE LOGIC ---
        // 1. Increased the weight for completing tasks significantly.
        double rawScore = (totalEmailsReceived * 0.5) + (meetingsAttended * 10) + (tasksCompleted * 5) + (meetingsScheduled * 3);

        // 2. Adjusted the "maximum" score to a more realistic baseline for a busy week.
        // This makes each action contribute more to the final score.
        // e.g., 100 emails, 8 meetings, 20 tasks, 3 scheduled meetings
        double maxPossibleScore = (100 * 0.5) + (8 * 10) + (20 * 5) + (3 * 3); // = 50 + 80 + 100 + 9 = 239

        // 3. Normalize the score to be out of 100.
        double normalizedScore = (rawScore / maxPossibleScore) * 100;
        
        // Ensure the score doesn't exceed 100, just in case of an exceptionally busy week
        normalizedScore = Math.min(normalizedScore, 100);
        // --- END OF NEW LOGIC ---

        // Build the DTO
        WorkLoadstatsdto dto = new WorkLoadstatsdto();
        dto.setPeriod(period);
        dto.setStartDate(startDate);
        dto.setEndDate(endDate);
        dto.setWorkloadScore(normalizedScore);
        
        dto.setEmailStats(Map.of("totalReceived", totalEmailsReceived));
        dto.setMeetingStats(Map.of("attended", meetingsAttended, "scheduled", meetingsScheduled));
        dto.setTaskStats(Map.of("completed", tasksCompleted));

        return dto;
    }
}