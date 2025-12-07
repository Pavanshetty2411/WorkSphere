package com.example.WorkSphere.controllers;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import com.example.WorkSphere.model.DailyRoutine;
import com.example.WorkSphere.model.RoutineItem;
import com.example.WorkSphere.model.User;
import com.example.WorkSphere.services.DailyRoutineServices;
import com.example.WorkSphere.services.UserSerives;

import java.time.LocalDate;
import java.util.Map;

@RestController
@RequestMapping("/api/routines")
public class DailyRoutineController {

    @Autowired private DailyRoutineServices dailyRoutineService;
    @Autowired private UserSerives userService;

    private User getAuthenticatedUser(OAuth2User oauth2User) {
        String email = oauth2User.getAttribute("email");
        return userService.findUserByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Authenticated user not found in database"));
    }

    @PostMapping("/generate")
    public ResponseEntity<DailyRoutine> generateRoutine(
            @AuthenticationPrincipal OAuth2User oauth2User,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        User user = getAuthenticatedUser(oauth2User);
        DailyRoutine routine = dailyRoutineService.generateRoutine(user, date);
        return ResponseEntity.status(HttpStatus.CREATED).body(routine);
    }
    
    @PostMapping("/{routineId}/items")
    public ResponseEntity<RoutineItem> addRoutineItem(
            @PathVariable Long routineId,
            @RequestBody RoutineItem routineItem) {
        return dailyRoutineService.addManualTaskToRoutine(routineId, routineItem)
                .map(item -> ResponseEntity.status(HttpStatus.CREATED).body(item))
                .orElse(ResponseEntity.notFound().build());
    }


    @GetMapping
    public ResponseEntity<?> getRoutine(
            @AuthenticationPrincipal OAuth2User oauth2User,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        User user = getAuthenticatedUser(oauth2User);
        
        return dailyRoutineService.getRoutineForDate(user, date)
                .map(routine -> {
                    // Check if all items are completed
                    boolean allCompleted = routine.getItems().stream().allMatch(RoutineItem::isCompleted);
                    if (allCompleted && !routine.getItems().isEmpty()) {
                        return ResponseEntity.ok(Map.of("message", "All work has been completed for today!"));
                    }
                    return ResponseEntity.ok(routine);
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/items/{itemId}")
    public ResponseEntity<RoutineItem> updateRoutineItem(
            @PathVariable Long itemId,
            @RequestBody RoutineItem routineItemDetails) {
        return dailyRoutineService.updateRoutineItem(itemId, routineItemDetails)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PatchMapping("/items/{itemId}/complete")
    public ResponseEntity<RoutineItem> markItemAsComplete(@PathVariable Long itemId) {
        return dailyRoutineService.markItemAsComplete(itemId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }



    @DeleteMapping("/items/{itemId}")
    public ResponseEntity<Void> deleteRoutineItem(@PathVariable Long itemId) {
        dailyRoutineService.deleteRoutineItem(itemId);
        return ResponseEntity.noContent().build();
    }
}
