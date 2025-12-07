package com.example.WorkSphere.services;
import com.example.WorkSphere.model.RoutineItem.SourceType;
import com.example.WorkSphere.model.*;
import com.example.WorkSphere.repositories.CalendarEventRepository;
import com.example.WorkSphere.repositories.DailyRoutineRepository;
import com.example.WorkSphere.repositories.EmailRepository;
import com.example.WorkSphere.repositories.RoutineItemRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.io.IOException;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class DailyRoutineServices {

    @Autowired private DailyRoutineRepository dailyRoutineRepository;
    @Autowired private RoutineItemRepository routineItemRepository;
    @Autowired private CalendarEventRepository calendarEventRepository;
    @Autowired private EmailClusterServices emailClusterService;
    
    private final WebClient webClient;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${gemini.api.key}")
    private String apiKey;

    @Autowired
    public DailyRoutineServices(WebClient.Builder webClientBuilder) {
        this.webClient = webClientBuilder.baseUrl("https://generativelanguage.googleapis.com").build();
    }

    private static class ExtractedTask {
        public String taskDescription;
        public int estimatedMinutes;
    }

    @Transactional
    public DailyRoutine generateRoutine(User user, LocalDate date) {
        dailyRoutineRepository.findByOwnerAndRoutineDate(user, date).ifPresent(dailyRoutineRepository::delete);

        DailyRoutine routine = new DailyRoutine();
        routine.setOwner(user);
        routine.setRoutineDate(date);
        routine.setGeneratedTimestamp(LocalDateTime.now());

        List<CalendarEvent> calendarEvents = calendarEventRepository.findAllByOwnerAndStartTimeBetween(
                user, date.atStartOfDay(), date.atTime(LocalTime.MAX));
        
        List<Email> workEmails = emailClusterService.getEmailsByClusterName(user, "Work", PageRequest.of(0, 20)).getContent();
        List<ExtractedTask> tasksFromEmails = extractAndEstimateTasksFromEmails(workEmails).block();

        Set<RoutineItem> items = new TreeSet<>(Comparator.comparing(RoutineItem::getStartTime));

        for (CalendarEvent event : calendarEvents) {
            items.add(createRoutineItem(routine, event.getStartTime().toLocalTime().minusMinutes(15), event.getStartTime().toLocalTime(), "Prepare for: " + event.getTitle(), RoutineItem.SourceType.MANUAL));
            items.add(createRoutineItem(routine, event.getStartTime().toLocalTime(), event.getEndTime().toLocalTime(), event.getTitle(), RoutineItem.SourceType.CALENDAR_EVENT));
        }

        items.add(createRoutineItem(routine, LocalTime.of(12, 30), LocalTime.of(13, 15), "Lunch Break", RoutineItem.SourceType.BREAK));
        scheduleTasksInGaps(items, tasksFromEmails, user.getPreferredRoutineStartTime(), routine);
        
        // --- NEW GAP-FILLING LOGIC ---
        fillScheduleGaps(items, user.getPreferredRoutineStartTime(), routine);

        routine.setItems(items);
        return dailyRoutineRepository.save(routine);
    }

    private void fillScheduleGaps(Set<RoutineItem> items, LocalTime shiftStartTime, DailyRoutine routine) {
        List<RoutineItem> sortedItems = new ArrayList<>(items);
        LocalTime lastEndTime = shiftStartTime;
        LocalTime shiftEndTime = shiftStartTime.plusHours(9);

        // Fill gap before the first item
        if (!sortedItems.isEmpty() && sortedItems.get(0).getStartTime().isAfter(lastEndTime)) {
            items.add(createRoutineItem(routine, lastEndTime, sortedItems.get(0).getStartTime(), "Free Time", RoutineItem.SourceType.BREAK));
        }

        // Fill gaps between items
        for (RoutineItem item : sortedItems) {
            if (item.getStartTime().isAfter(lastEndTime)) {
                items.add(createRoutineItem(routine, lastEndTime, item.getStartTime(), "Free Time", RoutineItem.SourceType.BREAK));
            }
            lastEndTime = item.getEndTime();
        }

        // Fill gap after the last item until the end of the shift
        if (lastEndTime.isBefore(shiftEndTime)) {
            items.add(createRoutineItem(routine, lastEndTime, shiftEndTime, "Free Time / Wind Down", RoutineItem.SourceType.BREAK));
        }
    }
    
    @Transactional
    public Optional<RoutineItem> addManualTaskToRoutine(Long routineId, RoutineItem newTask) {
        return dailyRoutineRepository.findById(routineId).map(routine -> {
            newTask.setRoutine(routine);
            newTask.setSourceType(SourceType.MANUAL); // Mark it as a manually added task
            return routineItemRepository.save(newTask);
        });
    }
    
    public void deleteRoutineItem(Long itemId) {
        routineItemRepository.deleteById(itemId);
    }
    // ... (The rest of the file remains exactly the same as before)
    private Mono<List<ExtractedTask>> extractAndEstimateTasksFromEmails(List<Email> emails) {
        if (emails.isEmpty()) {
            return Mono.just(Collections.emptyList());
        }

        String emailContent = emails.stream()
                .map(email -> "Subject: " + email.getSubject() + "\nBody: " + email.getBody())
                .collect(Collectors.joining("\n---\n"));

        String url = "/v1/models/gemini-2.5-flash:generateContent?key=" + apiKey;
        String prompt = "You are a productivity assistant. Read the following emails and identify actionable tasks. For each task, provide a concise description and estimate the time required in minutes. " +
                "Return ONLY a valid JSON array of objects, where each object has two keys: 'taskDescription' and 'estimatedMinutes'.\n\n" +
                "Example Response:\n" +
                "[\n" +
                "  {\n" +
                "    \"taskDescription\": \"Draft the project proposal\",\n" +
                "    \"estimatedMinutes\": 90\n" +
                "  },\n" +
                "  {\n" +
                "    \"taskDescription\": \"Reply to John's inquiry about the Q3 report\",\n" +
                "    \"estimatedMinutes\": 15\n" +
                "  }\n" +
                "]\n\n" +
                "--- EMAILS TO ANALYZE ---\n" +
                emailContent;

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
                .map(responseNode -> {
                    try {
                        String jsonText = responseNode.path("candidates").get(0).path("content").path("parts").get(0).path("text").asText("[]").trim();
                        if (jsonText.startsWith("```json")) {
                            jsonText = jsonText.substring(7, jsonText.length() - 3).trim();
                        }
                        return objectMapper.readValue(jsonText, new TypeReference<List<ExtractedTask>>() {});
                    } catch (IOException e) {
                        e.printStackTrace();
                        return Collections.<ExtractedTask>emptyList();
                    }
                })
                .onErrorReturn(Collections.emptyList());
    }
    
    private void scheduleTasksInGaps(Set<RoutineItem> items, List<ExtractedTask> tasks, LocalTime dayStartTime, DailyRoutine routine) {
        if (tasks == null || tasks.isEmpty()) return;

        List<RoutineItem> sortedSchedule = new ArrayList<>(items);
        LocalTime lastEndTime = dayStartTime;

        for (RoutineItem scheduledItem : sortedSchedule) {
            LocalTime gapStart = lastEndTime;
            LocalTime gapEnd = scheduledItem.getStartTime();
            long gapMinutes = java.time.Duration.between(gapStart, gapEnd).toMinutes();

            for (Iterator<ExtractedTask> iterator = tasks.iterator(); iterator.hasNext();) {
                ExtractedTask task = iterator.next();
                if (task.estimatedMinutes <= gapMinutes) {
                    items.add(createRoutineItem(routine, gapStart, gapStart.plusMinutes(task.estimatedMinutes), task.taskDescription, RoutineItem.SourceType.EMAIL));
                    gapStart = gapStart.plusMinutes(task.estimatedMinutes);
                    gapMinutes -= task.estimatedMinutes;
                    iterator.remove();
                }
            }
            lastEndTime = scheduledItem.getEndTime();
        }
    }

    private RoutineItem createRoutineItem(DailyRoutine routine, LocalTime start, LocalTime end, String description, RoutineItem.SourceType type) {
        RoutineItem item = new RoutineItem();
        item.setRoutine(routine);
        item.setStartTime(start);
        item.setEndTime(end);
        item.setTaskDescription(description);
        item.setSourceType(type);
        return item;
    }

    public Optional<DailyRoutine> getRoutineForDate(User user, LocalDate date) {
        return dailyRoutineRepository.findByOwnerAndRoutineDate(user, date);
    }

    @Transactional
    public Optional<RoutineItem> updateRoutineItem(Long itemId, RoutineItem updatedDetails) {
        return routineItemRepository.findById(itemId)
                .map(item -> {
                    item.setTaskDescription(updatedDetails.getTaskDescription());
                    item.setStartTime(updatedDetails.getStartTime());
                    item.setEndTime(updatedDetails.getEndTime());
                    return routineItemRepository.save(item);
                });
    }

    @Transactional
    public Optional<RoutineItem> markItemAsComplete(Long itemId) {
        return routineItemRepository.findById(itemId)
                .map(item -> {
                    item.setCompleted(true);
                    return routineItemRepository.save(item);
                });
    }
}