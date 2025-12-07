package com.example.WorkSphere.services;
import com.example.WorkSphere.model.*;
import com.example.WorkSphere.repositories.CalendarEventRepository;
import com.example.WorkSphere.repositories.EmailRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.google.api.client.auth.oauth2.Credential;
import com.google.api.client.googleapis.auth.oauth2.GoogleCredential;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.client.util.DateTime;
import com.google.api.services.calendar.Calendar;
import com.google.api.services.calendar.model.Event;
import com.google.api.services.calendar.model.EventDateTime;
import com.google.api.services.calendar.model.Events;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Pageable;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.ZoneId; // --- 1. ADD THIS IMPORT ---
import java.time.ZonedDateTime; // --- 2. ADD THIS IMPORT ---
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class CalendarEventServices {

    private final CalendarEventRepository calendarEventRepository;
    private final EmailClusterServices emailClusterService;
    private final WebClient webClient;
    @Autowired private EmailRepository emailRepository;


    @Value("${gemini.api.key}")
    private String apiKey;

    private static final String APPLICATION_NAME = "WorkSphere";
    private static final String PRIMARY_CALENDAR_ID = "primary";

    @Autowired
    public CalendarEventServices(WebClient.Builder webClientBuilder,
                           CalendarEventRepository calendarEventRepository,
                           EmailClusterServices emailClusterService) {
        this.webClient = webClientBuilder.baseUrl("https://generativelanguage.googleapis.com").build();
        this.calendarEventRepository = calendarEventRepository;
        this.emailClusterService = emailClusterService;
    }

    @Transactional
    public void syncCalendarEvents(User user, OAuth2AuthorizedClient authorizedClient) throws IOException {
        Calendar calendarService = buildCalendarService(authorizedClient);
        Events events = calendarService.events().list(PRIMARY_CALENDAR_ID)
                .setTimeMin(new DateTime(System.currentTimeMillis()))
                .setOrderBy("startTime")
                .setSingleEvents(true)
                .execute();

        for (Event event : events.getItems()) {
            calendarEventRepository.findByExternalEventIdAndOwner(event.getId(), user)
                    .orElseGet(() -> {
                        CalendarEvent newEvent = new CalendarEvent();
                        updateLocalEventFromGoogleEvent(newEvent, event);
                        newEvent.setOwner(user);
                        return calendarEventRepository.save(newEvent);
                    });
        }
    }

    @Transactional
    public void syncEmailEvents(User user, OAuth2AuthorizedClient authorizedClient, Pageable pageable) {
        List<Email> meetingEmails = emailClusterService.getEmailsByClusterName(user, "Meeting Invitation", pageable).getContent();
        System.out.println("Found " + meetingEmails.size() + " emails in 'Meeting Invitation' cluster.");

        for (Email email : meetingEmails) {
            System.out.println("Processing email with subject: '" + email.getSubject() + "'");

            Optional<CalendarEvent> eventDetailsOpt = parseEventFromEmail(email.getSubject(), email.getBody(), user).blockOptional();

            if (eventDetailsOpt.isPresent()) {
                CalendarEvent eventDetails = eventDetailsOpt.get();
                System.out.println("--> AI successfully extracted event: " + eventDetails.getTitle());
                try {
                    System.out.println("--> Attempting to create event in Google Calendar...");
                    createEvent(eventDetails, user, authorizedClient);
                    System.out.println("--> Event created successfully!");
                } catch (IOException e) {
                    System.err.println("--> FAILED to create event in Google Calendar: " + e.getMessage());
                }
            } else {
                System.out.println("--> AI did not extract valid event details from this email.");
            }
        }
    }

    private Mono<CalendarEvent> parseEventFromEmail(String subject, String body, User user) {
        String url = "/v1/models/gemini-2.5-flash:generateContent?key=" + apiKey;

        String prompt = "You are an expert event parser. Analyze the email subject and body to extract meeting details. " +
                        "Return ONLY a valid JSON object with 'title', 'startTime', and 'endTime' in ISO 8601 format (YYYY-MM-DDTHH:mm:ssZ). " + // Added Z to prompt
                        "If you cannot determine the details, return an empty JSON object {}. \n\n" +
                        "--- Email ---\n" +
                        "Subject: " + subject + "\n" +
                        "Body: " + body + "\n\n" +
                        "JSON Response:";

        PartDto part = new PartDto();
        part.setText(prompt);
        ContentDto content = new ContentDto();
        content.setParts(List.of(part));
        GeminiRequestDto requestDto = new GeminiRequestDto();
        requestDto.setContents(List.of(content));

        return webClient.post()
                .uri(url)
                .body(BodyInserters.fromValue(requestDto))
                .retrieve()
                .bodyToMono(JsonNode.class)
                .doOnError(error -> System.err.println("--> Error calling Gemini API for event parsing: " + error.getMessage()))
                .flatMap(responseNode -> {
                    // --- DIAGNOSTIC LOGGING ---
                    System.out.println("================= RAW GEMINI RESPONSE =================");
                    System.out.println(responseNode.toPrettyString());
                    System.out.println("=====================================================");
                    // --- END LOGGING ---

                    try {
                         if (!responseNode.has("candidates") || responseNode.get("candidates").isEmpty()) {
                           System.err.println("--> Gemini response for event parsing contains no candidates.");
                           return Mono.empty();
                       }
                        String jsonText = responseNode.path("candidates").get(0).path("content").path("parts").get(0).path("text").asText("{}").trim();
                        if (jsonText.startsWith("```json")) {
                            jsonText = jsonText.substring(7, jsonText.length() - 3).trim();
                        }
                        
                        JsonNode eventJson = new com.fasterxml.jackson.databind.ObjectMapper().readTree(jsonText);

                        if (eventJson.has("title") && eventJson.has("startTime")) {
                            CalendarEvent event = new CalendarEvent();
                            event.setTitle(eventJson.get("title").asText());

                            // --- 3. THIS IS THE FIX ---
                            // Parse as ZonedDateTime, convert to system-default time, then get LocalDateTime
                            ZonedDateTime startTimeZoned = ZonedDateTime.parse(eventJson.get("startTime").asText(), DateTimeFormatter.ISO_ZONED_DATE_TIME);
                            LocalDateTime startTime = startTimeZoned.withZoneSameInstant(ZoneId.systemDefault()).toLocalDateTime();
                            event.setStartTime(startTime);
                            
                            LocalDateTime endTime;
                            if (eventJson.has("endTime") && !eventJson.get("endTime").asText().isEmpty()) {
                                // --- 4. THIS IS THE SECOND FIX ---
                                ZonedDateTime endTimeZoned = ZonedDateTime.parse(eventJson.get("endTime").asText(), DateTimeFormatter.ISO_ZONED_DATE_TIME);
                                endTime = endTimeZoned.withZoneSameInstant(ZoneId.systemDefault()).toLocalDateTime();
                            } else {
                                endTime = startTime.plusHours(1);
                            }
                            event.setEndTime(endTime);
                            // --- END OF FIXES ---

                            event.setAutoScheduled(true);
                            return Mono.just(event);
                        }
                    } catch (Exception e) {
                        System.err.println("--> Error parsing JSON from Gemini: " + e.getMessage());
                        return Mono.empty();
                    }
                    return Mono.empty();
                })
                .flatMap(parsedEvent -> {
                    List<CalendarEvent> conflictingEvents = calendarEventRepository.findOverlappingEvents(
                        user, parsedEvent.getStartTime(), parsedEvent.getEndTime()
                    );

                    if (!conflictingEvents.isEmpty()) {
                        System.err.println("--> CONFLICT DETECTED: An event already exists for the time slot parsed from email '" + parsedEvent.getTitle() + "'");
                        return Mono.empty();
                    }
                    return Mono.just(parsedEvent);
                })
                .onErrorResume(e -> {
                    System.err.println("--> Reactive chain error during event parsing: " + e.getMessage());
                    return Mono.empty();
                });
    }

    @Transactional
    public Optional<CalendarEvent> createEventFromEmail(String emailId, User user, OAuth2AuthorizedClient authorizedClient) throws IOException {
        Optional<Email> emailOpt = emailRepository.findById(emailId);
        if (emailOpt.isEmpty()) {
            return Optional.empty();
        }

        Email email = emailOpt.get();
        System.out.println("Attempting to create event from email: " + email.getSubject());

        Optional<CalendarEvent> eventDetailsOpt = parseEventFromEmail(email.getSubject(), email.getBody(), user).blockOptional();

        if (eventDetailsOpt.isPresent()) {
            CalendarEvent eventDetails = eventDetailsOpt.get();
            System.out.println("--> AI successfully extracted event: " + eventDetails.getTitle());
            CalendarEvent createdEvent = createEvent(eventDetails, user, authorizedClient);
            return Optional.of(createdEvent);
        } else {
            System.out.println("--> AI did not extract valid event details from this email.");
            return Optional.empty();
        }
    }


    @Transactional
    public CalendarEvent createEvent(CalendarEvent event, User user, OAuth2AuthorizedClient authorizedClient) throws IOException {
        Calendar calendarService = buildCalendarService(authorizedClient);
        Event googleEvent = new Event().setSummary(event.getTitle());

        DateTime startDateTime = new DateTime(Date.from(event.getStartTime().atZone(ZoneId.systemDefault()).toInstant()));
        EventDateTime start = new EventDateTime().setDateTime(startDateTime);
        googleEvent.setStart(start);

        DateTime endDateTime = new DateTime(Date.from(event.getEndTime().atZone(ZoneId.systemDefault()).toInstant()));
        EventDateTime end = new EventDateTime().setDateTime(endDateTime);
        googleEvent.setEnd(end);

        Event createdEvent = calendarService.events().insert(PRIMARY_CALENDAR_ID, googleEvent).execute();

        event.setExternalEventId(createdEvent.getId());
        event.setOwner(user);
        return calendarEventRepository.save(event);
    }

    @Transactional
    public Optional<CalendarEvent> createNewEvent(CreateEventDto eventDto, User user, OAuth2AuthorizedClient authorizedClient) throws IOException {
        List<CalendarEvent> conflictingEvents = calendarEventRepository.findOverlappingEvents(
            user, eventDto.getStartTime(), eventDto.getEndTime()
        );

        if (!conflictingEvents.isEmpty()) {
            System.err.println("--> CONFLICT: You already have a meeting scheduled at this time.");
            return Optional.empty();
        }

        CalendarEvent newEvent = new CalendarEvent();
        newEvent.setTitle(eventDto.getTitle());
        newEvent.setDescription(eventDto.getDescription());
        newEvent.setStartTime(eventDto.getStartTime());
        newEvent.setEndTime(eventDto.getEndTime());
        newEvent.setOwner(user);

        Calendar calendarService = buildCalendarService(authorizedClient);
        Event googleEvent = new Event().setSummary(newEvent.getTitle());

        DateTime startDateTime = new DateTime(Date.from(newEvent.getStartTime().atZone(ZoneId.systemDefault()).toInstant()));
        EventDateTime start = new EventDateTime().setDateTime(startDateTime);
        googleEvent.setStart(start);

        DateTime endDateTime = new DateTime(Date.from(newEvent.getEndTime().atZone(ZoneId.systemDefault()).toInstant()));
        EventDateTime end = new EventDateTime().setDateTime(endDateTime);
        googleEvent.setEnd(end);

        Event createdEvent = calendarService.events().insert(PRIMARY_CALENDAR_ID, googleEvent).execute();

        newEvent.setExternalEventId(createdEvent.getId());
        return Optional.of(calendarEventRepository.save(newEvent));
    }

    @Transactional
    public Optional<CalendarEvent> updateEvent(String eventId, CreateEventDto updatedDetails, OAuth2AuthorizedClient authorizedClient) throws IOException {
        Optional<CalendarEvent> existingEventOpt = calendarEventRepository.findById(eventId);
        if (existingEventOpt.isEmpty()) {
            return Optional.empty();
        }

        CalendarEvent existingEvent = existingEventOpt.get();
        Calendar calendarService = buildCalendarService(authorizedClient);

        Event googleEvent = calendarService.events().get(PRIMARY_CALENDAR_ID, existingEvent.getExternalEventId()).execute();

        googleEvent.setSummary(updatedDetails.getTitle());

        DateTime startDateTime = new DateTime(Date.from(updatedDetails.getStartTime().atZone(ZoneId.systemDefault()).toInstant()));
        googleEvent.setStart(new EventDateTime().setDateTime(startDateTime));

        DateTime endDateTime = new DateTime(Date.from(updatedDetails.getEndTime().atZone(ZoneId.systemDefault()).toInstant()));
        googleEvent.setEnd(new EventDateTime().setDateTime(endDateTime));
        
        calendarService.events().update(PRIMARY_CALENDAR_ID, googleEvent.getId(), googleEvent).execute();

        existingEvent.setTitle(updatedDetails.getTitle());
        existingEvent.setDescription(updatedDetails.getDescription());
        existingEvent.setStartTime(updatedDetails.getStartTime());
        existingEvent.setEndTime(updatedDetails.getEndTime());
        CalendarEvent savedEvent = calendarEventRepository.save(existingEvent);
        return Optional.of(savedEvent);
    }

    @Transactional
    public void deleteEvent(String eventId, OAuth2AuthorizedClient authorizedClient) throws IOException {
        Optional<CalendarEvent> eventOpt = calendarEventRepository.findById(eventId);
        if (eventOpt.isPresent()) {
            CalendarEvent event = eventOpt.get();
            Calendar calendarService = buildCalendarService(authorizedClient);
            calendarService.events().delete(PRIMARY_CALENDAR_ID, event.getExternalEventId()).execute();
            calendarEventRepository.delete(event);
        }
    }

    public List<CalendarEvent> getEventsForUserInRange(User user, LocalDateTime start, LocalDateTime end) {
        return calendarEventRepository.findAllByOwnerAndStartTimeBetween(user, start, end);
    }

    public Optional<CalendarEvent> getEventById(String id) {
        return calendarEventRepository.findById(id);
    }

    private void updateLocalEventFromGoogleEvent(CalendarEvent localEvent, Event googleEvent) {
        localEvent.setExternalEventId(googleEvent.getId());
        localEvent.setTitle(googleEvent.getSummary());
        localEvent.setDescription(googleEvent.getDescription());

        DateTime start = googleEvent.getStart().getDateTime();
        if (start != null) {
            localEvent.setStartTime(LocalDateTime.ofInstant(new Date(start.getValue()).toInstant(), ZoneId.systemDefault()));
        }
        DateTime end = googleEvent.getEnd().getDateTime();
        if (end != null) {
            localEvent.setEndTime(LocalDateTime.ofInstant(new Date(end.getValue()).toInstant(), ZoneId.systemDefault()));
        }
    }

    private Calendar buildCalendarService(OAuth2AuthorizedClient authorizedClient) {
        String accessToken = authorizedClient.getAccessToken().getTokenValue();
        Credential credential = new GoogleCredential().setAccessToken(accessToken);
        return new Calendar.Builder(new NetHttpTransport(), GsonFactory.getDefaultInstance(), credential)
                .setApplicationName(APPLICATION_NAME)
                .build();
    }
}