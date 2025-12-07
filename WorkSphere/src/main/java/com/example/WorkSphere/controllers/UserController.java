package com.example.WorkSphere.controllers;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import com.example.WorkSphere.model.User;
import com.example.WorkSphere.services.UserSerives;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/users")
public class UserController {

    @Autowired
    private UserSerives userService;

    /**
     * This private helper method is now more robust.
     * It will find the user in the database, OR it will create them if they don't exist.
     * This solves the timing issue.
     */
    private User getAuthenticatedUser(OAuth2User oauth2User) {
        String email = oauth2User.getAttribute("email");
        // We now use the processOAuthPostLogin method which handles both finding and creating.
        return userService.processOAuthPostLogin(oauth2User);
    }

    /**
     * GET /api/users/me
     * Retrieves the profile of the currently authenticated user.
     */
    @GetMapping("/me")
    public ResponseEntity<User> getCurrentUser(@AuthenticationPrincipal OAuth2User oauth2User) {
        User user = getAuthenticatedUser(oauth2User);
        return ResponseEntity.ok(user);
    }

    /**
     * PUT /api/users/me
     * Updates the profile of the currently authenticated user.
     */
    @PutMapping("/me")
    public ResponseEntity<User> updateUserProfile(
            @AuthenticationPrincipal OAuth2User oauth2User,
            @RequestBody User userDetails) {
        User currentUser = getAuthenticatedUser(oauth2User);
        User updatedUser = userService.updateUserProfile(currentUser, userDetails);
        return ResponseEntity.ok(updatedUser);
    }

    /**
     * DELETE /api/users/me
     * Deletes the account of the currently authenticated user and all their data.
     */
    @DeleteMapping("/me")
    public ResponseEntity<Void> deleteUser(@AuthenticationPrincipal OAuth2User oauth2User) {
        User currentUser = getAuthenticatedUser(oauth2User);
        userService.deleteUser(currentUser);
        return ResponseEntity.noContent().build();
    }
}
