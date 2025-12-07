package com.example.WorkSphere.repositories;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.example.WorkSphere.model.CalendarEvent;
import com.example.WorkSphere.model.User;

public interface CalendarEventRepository extends JpaRepository<CalendarEvent, String> {
    /**
     * Finds a calendar event by the ID it has on Google's servers to prevent duplicates.
     * @param externalEventId The event ID from the Google Calendar API.
     * @param owner The user who owns the event.
     * @return An Optional containing the CalendarEvent if found.
     */
    Optional<CalendarEvent> findByExternalEventIdAndOwner(String externalEventId, User owner);

    /**
     * Finds all events for a user that fall within a specific time range.
     * @param owner The user who owns the events.
     * @param startTime The start of the date range.
     * @param endTime The end of the date range.
     * @return A list of calendar events.
     */
    List<CalendarEvent> findAllByOwnerAndStartTimeBetween(User owner, LocalDateTime startTime, LocalDateTime endTime);
    /**
     * Finds any events for a user that overlap with a given time range.
     * An overlap occurs if an existing event starts before the new one ends,
     * AND ends after the new one starts.
     */
    @Query("SELECT e FROM CalendarEvent e WHERE e.owner = ?1 AND e.startTime < ?3 AND e.endTime > ?2")
    List<CalendarEvent> findOverlappingEvents(User owner, LocalDateTime newStartTime, LocalDateTime newEndTime);
}
