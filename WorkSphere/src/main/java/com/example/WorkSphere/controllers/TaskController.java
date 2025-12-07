package com.example.WorkSphere.controllers;

import com.example.WorkSphere.model.PersistentTask;
import com.example.WorkSphere.model.TaskProgressUpdateDto;
import com.example.WorkSphere.model.User;
import com.example.WorkSphere.services.TaskService;
import com.example.WorkSphere.services.UserSerives;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.annotation.RegisteredOAuth2AuthorizedClient;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/tasks")
public class TaskController {

    @Autowired
    private TaskService taskService;
    @Autowired
    private UserSerives userService;

    private User getAuthenticatedUser(OAuth2User oauth2User) {
        return userService.processOAuthPostLogin(oauth2User);
    }

    /**
     * GET /api/tasks
     * Fetches all tasks for the authenticated user (for the new Tasks page).
     */
    @GetMapping
    public ResponseEntity<List<PersistentTask>> getAllTasks(@AuthenticationPrincipal OAuth2User oauth2User) {
        User user = getAuthenticatedUser(oauth2User);
        return ResponseEntity.ok(taskService.getAllTasksForUser(user));
    }

    /**
     * Endpoint for (Show pending work on dashboard)
     */
    @GetMapping("/pending")
    public ResponseEntity<List<PersistentTask>> getPendingTasks(@AuthenticationPrincipal OAuth2User oauth2User) {
        User user = getAuthenticatedUser(oauth2User);
        return ResponseEntity.ok(taskService.getPendingTasksForUser(user));
    }

    /**
     * Endpoint for creating a new task
     */
    @PostMapping
    public ResponseEntity<PersistentTask> createNewTask(@AuthenticationPrincipal OAuth2User oauth2User, @RequestBody PersistentTask task) {
        User user = getAuthenticatedUser(oauth2User);
        return ResponseEntity.status(HttpStatus.CREATED).body(taskService.createNewTask(user, task));
    }
    
    // --- NEW ENDPOINT FOR SYNCING ---
    /**
     * POST /api/tasks/sync-from-email
     * Triggers a scan of the user's "Work" emails to find and create new tasks.
     */
    @PostMapping("/sync-from-email")
    public ResponseEntity<String> syncTasksFromEmail(@AuthenticationPrincipal OAuth2User oauth2User) {
        User user = getAuthenticatedUser(oauth2User);
        try {
            taskService.syncTasksFromEmails(user);
            return ResponseEntity.ok("Task sync completed.");
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Failed to sync tasks: " + e.getMessage());
        }
    }
    // --- END NEW ENDPOINT ---

    /**
     * Endpoint for (Slider + Send Button)
     */
    @PutMapping("/{taskId}/progress")
    public ResponseEntity<PersistentTask> updateProgress(
            @AuthenticationPrincipal OAuth2User oauth2User,
            @RegisteredOAuth2AuthorizedClient("google") OAuth2AuthorizedClient authorizedClient,
            @PathVariable Long taskId,
            @RequestBody TaskProgressUpdateDto progressUpdate) { // Use the new DTO
        
        User user = getAuthenticatedUser(oauth2User);
        int progress = progressUpdate.getProgress();

        return taskService.updateTaskProgress(taskId, progress, user, authorizedClient)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
}