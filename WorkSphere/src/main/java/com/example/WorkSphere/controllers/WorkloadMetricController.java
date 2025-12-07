package com.example.WorkSphere.controllers;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.example.WorkSphere.model.User;
import com.example.WorkSphere.model.WorkLoadstatsdto;
import com.example.WorkSphere.services.UserSerives;
import com.example.WorkSphere.services.WorkloadMetricServices;

@RestController
@RequestMapping("/api/workload")
public class WorkloadMetricController {

    @Autowired private WorkloadMetricServices workloadService;
    @Autowired private UserSerives userService;

    private User getAuthenticatedUser(OAuth2User oauth2User) {
        String email = oauth2User.getAttribute("email");
        return userService.findUserByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Authenticated user not found in database"));
    }

    /**
     * GET /api/workload/stats?period=daily
     * GET /api/workload/stats?period=weekly
     *
     * Fetches calculated workload statistics for the authenticated user.
     * @param oauth2User The currently logged-in user.
     * @param period The time frame for the stats ("daily" or "weekly").
     * @return A DTO containing all the calculated metrics.
     */
    @GetMapping("/stats")
    public ResponseEntity<WorkLoadstatsdto> getWorkloadStats(
            @AuthenticationPrincipal OAuth2User oauth2User,
            @RequestParam(defaultValue = "daily") String period) {
        User user = getAuthenticatedUser(oauth2User);
        WorkLoadstatsdto stats = workloadService.calculateWorkloadStats(user, period);
        return ResponseEntity.ok(stats);
    }
}
