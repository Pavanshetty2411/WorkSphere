package com.example.WorkSphere.services;

import com.example.WorkSphere.model.*;
import com.example.WorkSphere.repositories.DailyRoutineRepository; 
import com.example.WorkSphere.repositories.PersistentTaskRepository;
import com.example.WorkSphere.repositories.RoutineItemRepository; 
import com.fasterxml.jackson.databind.JsonNode; 
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page; 
import org.springframework.data.domain.PageRequest; 
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.LocalDate;
import java.time.LocalTime; 
import java.util.Collections; 
import java.util.List;
import java.util.Optional;

@Service
public class TaskService {

    @Autowired
    private PersistentTaskRepository taskRepository;
    @Autowired
    private EmailServices emailService; 
    
    @Autowired
    private DailyRoutineRepository dailyRoutineRepository;
    @Autowired
    private RoutineItemRepository routineItemRepository;
    
    @Autowired
    private EmailClusterServices emailClusterService;
    
    private final WebClient webClient;
    @Value("${gemini.api.key}")
    private String apiKey;

    @Autowired
    public TaskService(WebClient.Builder webClientBuilder) {
        this.webClient = webClientBuilder.baseUrl("https://generativelanguage.googleapis.com").build();
    }

    public List<PersistentTask> getPendingTasksForUser(User user) {
        return taskRepository.findByOwnerAndProgressLessThan(user, 100);
    }

    public List<PersistentTask> getAllTasksForUser(User user) {
        return taskRepository.findByOwner(user);
    }

    @Transactional
    public PersistentTask createNewTask(User user, PersistentTask task) {
        task.setOwner(user);
        return taskRepository.save(task);
    }

    @Transactional
    public Optional<PersistentTask> updateTaskProgress(Long taskId, int progress, User user, OAuth2AuthorizedClient authorizedClient) {
        Optional<PersistentTask> taskOpt = taskRepository.findById(taskId);
        if (taskOpt.isEmpty() || !taskOpt.get().getOwner().getId().equals(user.getId())) {
            return Optional.empty(); 
        }

        PersistentTask task = taskOpt.get();
        task.setProgress(progress);

        if (progress == 100) {
            task.setCompletedDate(LocalDate.now());
        } else {
            task.setCompletedDate(null);
        }

        PersistentTask updatedTask = taskRepository.save(task);

        if (progress >= 50 && progress < 100) {
            addOrUpdateTaskInDailyRoutine(updatedTask, user);
        }

        if (progress > 0 && task.getAssignerEmail() != null && !task.getAssignerEmail().isBlank()) {
            
            String emailBody = generateProgressEmailBody(task, user).block(); 
            String subject = String.format("Progress Update: %s (%d%%)", task.getTitle(), progress);

            SendEmailDto emailDto = new SendEmailDto();
            emailDto.setRecipient(task.getAssignerEmail());
            emailDto.setSubject(subject);
            emailDto.setBody(emailBody);

            try {
                emailService.sendEmail(user, emailDto, authorizedClient);
            } catch (Exception e) {
                System.err.println("Failed to send progress update email: " + e.getMessage());
            }
        }
        return Optional.of(updatedTask);
    }
    
    @Transactional
    public void syncTasksFromEmails(User user) {
        // 1. Get all emails from the "Work" cluster
        Page<Email> workEmailsPage = emailClusterService.getEmailsByClusterName(user, "Work", PageRequest.of(0, 100));
        List<Email> workEmails = workEmailsPage.getContent();

        if (workEmails.isEmpty()) {
            System.out.println("No emails found in 'Work' email cluster to sync.");
            return;
        }
        
        int newTasksAdded = 0;

        // 2. Iterate and add only new tasks
        for (Email email : workEmails) {
            String taskTitle = email.getSubject().trim();

            if (taskTitle.isEmpty() || taskTitle.length() > 255) {
                continue; // Skip empty or overly long subjects
            }

            // 3. Check if a task with this exact title already exists
            if (!taskRepository.existsByOwnerAndTitle(user, taskTitle)) {
                // 4. If not, create a new PersistentTask
                PersistentTask newTask = new PersistentTask();
                newTask.setOwner(user);
                newTask.setTitle(taskTitle); // Use the email subject as the task title
                newTask.setProgress(0);
                newTask.setAssignerEmail(email.getSender()); // Set the assigner to the email sender
                taskRepository.save(newTask);
                newTasksAdded++;
            }
        }
        System.out.println("Added " + newTasksAdded + " new tasks from email sync.");
    }
    
    
    private void addOrUpdateTaskInDailyRoutine(PersistentTask task, User user) {
        try {
            Optional<DailyRoutine> routineOpt = dailyRoutineRepository.findByOwnerAndRoutineDate(user, LocalDate.now());
            if (routineOpt.isEmpty()) {
                System.out.println("No routine found for today. Cannot add task " + task.getTitle());
                return;
            }
            DailyRoutine routine = routineOpt.get();

            final String taskDescription = "Work on: " + task.getTitle();
            boolean taskExists = routine.getItems().stream()
                .anyMatch(item -> 
                    // --- THIS IS THE FIX ---
                    item.getSourceType() == RoutineItem.SourceType.TASK && 
                    // --- END OF FIX ---
                    taskDescription.equals(item.getTaskDescription())
                );

            if (taskExists) {
                return;
            }

            RoutineItem newItem = new RoutineItem();
            newItem.setRoutine(routine);
            newItem.setTaskDescription(taskDescription);
            // --- THIS IS THE FIX ---
            newItem.setSourceType(RoutineItem.SourceType.TASK);
            // --- END OF FIX ---
            newItem.setCompleted(false);

            LocalTime lastEndTime = routine.getItems().stream()
                .map(RoutineItem::getEndTime)
                .max(LocalTime::compareTo)
                .orElse(user.getPreferredRoutineStartTime().minusMinutes(15)); 

            newItem.setStartTime(lastEndTime.plusMinutes(15));
            newItem.setEndTime(lastEndTime.plusMinutes(75));

            routineItemRepository.save(newItem);
            System.out.println("Added task '" + taskDescription + "' to daily routine.");

        } catch (Exception e) {
            System.err.println("Error adding task to daily routine: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private Mono<String> generateProgressEmailBody(PersistentTask task, User user) {
        String url = "/v1/models/gemini-2.5-flash:generateContent?key=" + apiKey;
        String prompt = String.format(
            "Write a brief, professional email body for a progress update. The user's name is %s. " +
            "The task is '%s' and it is now %d%% complete. " +
            "If the task is 100%% complete, state that it is finished. Otherwise, mention that work is ongoing. " +
            "Keep it to 2-3 sentences. Sign off with the user's name. " +
            "Return ONLY the raw text of the email body, starting with 'Hi,' or 'Hello,'.",
            user.getFullName(),
            task.getTitle(),
            task.getProgress()
        );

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
                        return responseNode.path("candidates").get(0).path("content").path("parts").get(0).path("text").asText();
                    } catch (Exception e) {
                        return "This is an automated update that the task '" + task.getTitle() + "' is now " + task.getProgress() + "% complete.\n\nThanks,\n" + user.getFullName();
                    }
                })
                .onErrorReturn("This is an automated update that the task '" + task.getTitle() + "' is now " + task.getProgress() + "% complete.\n\nThanks,\n" + user.getFullName());
    }
}