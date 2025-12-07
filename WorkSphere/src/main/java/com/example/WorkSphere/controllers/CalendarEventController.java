package com.example.WorkSphere.controllers;

import com.example.WorkSphere.model.CalendarEvent;
import com.example.WorkSphere.model.CreateEventDto;
import com.example.WorkSphere.model.User;
import com.example.WorkSphere.services.CalendarEventServices;
import com.example.WorkSphere.services.UserSerives;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.annotation.RegisteredOAuth2AuthorizedClient;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/calendar")
public class CalendarEventController {

    @Autowired private CalendarEventServices calendarService;
    @Autowired private UserSerives userService;

    private User getAuthenticatedUser(OAuth2User oauth2User) {
        String email = oauth2User.getAttribute("email");
        return userService.findUserByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Authenticated user not found in database"));
    }

    @PostMapping("/sync")
    public ResponseEntity<String> syncCalendar(
            @AuthenticationPrincipal OAuth2User oauth2User,
            @RegisteredOAuth2AuthorizedClient("google") OAuth2AuthorizedClient authorizedClient, Pageable pageable) {
        User user = getAuthenticatedUser(oauth2User);
        try {
            calendarService.syncCalendarEvents(user, authorizedClient);
            calendarService.syncEmailEvents(user,authorizedClient,pageable);
            return ResponseEntity.ok("Calendar sync completed successfully.");
        } catch (Exception e) {
            System.err.println("!!! An unexpected error occurred during calendar sync !!!");
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Failed to sync calendar: " + e.getMessage());
        }
    }

    @GetMapping("/events")
    public List<CalendarEvent> getEvents(
            @AuthenticationPrincipal OAuth2User oauth2User,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime start,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime end) {
        User user = getAuthenticatedUser(oauth2User);
        return calendarService.getEventsForUserInRange(user, start, end);
    }

    @GetMapping("/events/{id}")
    public ResponseEntity<CalendarEvent> getEventById(@PathVariable String id) {
        return calendarService.getEventById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }



    @PostMapping("/events")
    public ResponseEntity<?> createNewEvent(
            @AuthenticationPrincipal OAuth2User oauth2User,
            @RegisteredOAuth2AuthorizedClient("google") OAuth2AuthorizedClient authorizedClient,
            @RequestBody CreateEventDto eventDto) {
        User user = getAuthenticatedUser(oauth2User);
        try {
            Optional<CalendarEvent> createdEventOptional = calendarService.createNewEvent(eventDto, user, authorizedClient);

            if (createdEventOptional.isPresent()) {
                return ResponseEntity.status(HttpStatus.CREATED).body(createdEventOptional.get());
            } else {
                return ResponseEntity.status(HttpStatus.CONFLICT).body("An event already exists at this time.");
            }
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to create event in Google Calendar", e);
        }
    }

    @PutMapping("/events/{id}")
    public ResponseEntity<CalendarEvent> updateEvent(
            @PathVariable String id,
            @RequestBody CreateEventDto eventDetails,
            @RegisteredOAuth2AuthorizedClient("google") OAuth2AuthorizedClient authorizedClient) {
        try {
            return calendarService.updateEvent(id, eventDetails, authorizedClient)
                    .map(ResponseEntity::ok)
                    .orElse(ResponseEntity.notFound().build());
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to update event in Google Calendar", e);
        }
    }

    @DeleteMapping("/events/{id}")
    public ResponseEntity<String> deleteEvent(
            @PathVariable String id,
            @RegisteredOAuth2AuthorizedClient("google") OAuth2AuthorizedClient authorizedClient) {
        try {
            calendarService.deleteEvent(id, authorizedClient);
            return ResponseEntity.ok("Event Deleted successfully.");
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to delete event from Google Calendar", e);
        }
    }
}