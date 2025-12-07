package com.example.WorkSphere.controllers;

import com.example.WorkSphere.model.Email;
import com.example.WorkSphere.model.SendEmailDto;
import com.example.WorkSphere.model.User;
import com.example.WorkSphere.services.EmailClusterServices;
import com.example.WorkSphere.services.EmailServices;
import com.example.WorkSphere.services.UserSerives;

import jakarta.mail.MessagingException;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.annotation.RegisteredOAuth2AuthorizedClient;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/emails")
public class EmailController {

    @Autowired private EmailServices emailService;
    @Autowired private EmailClusterServices emailClusterService; 
    @Autowired private UserSerives userService;

    private User getAuthenticatedUser(OAuth2User oauth2User) {
        return userService.processOAuthPostLogin(oauth2User);
    }
    @PostMapping("/send")
    public ResponseEntity<String> sendEmail(
            @AuthenticationPrincipal OAuth2User oauth2User,
            @RegisteredOAuth2AuthorizedClient("google") OAuth2AuthorizedClient authorizedClient,
            @RequestBody SendEmailDto emailDto) {
        User user = getAuthenticatedUser(oauth2User);
        try {
            emailService.sendEmail(user, emailDto, authorizedClient);
            return ResponseEntity.ok("Email sent successfully.");
        } catch (MessagingException | IOException e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Failed to send email: " + e.getMessage());
        }
    }

    @PostMapping("/sync")
    public ResponseEntity<String> syncEmails(
            @AuthenticationPrincipal OAuth2User oauth2User,
            @RegisteredOAuth2AuthorizedClient("google") OAuth2AuthorizedClient authorizedClient) {
        
        // --- DIAGNOSTIC LOGGING ---
        System.out.println("\n\n--- Received request to /api/emails/sync ---");
        
        User user = getAuthenticatedUser(oauth2User);
        try {
            System.out.println("--- Starting email synchronization for user: " + user.getEmail() + " ---");
            emailService.syncUserEmails(user, authorizedClient);
            System.out.println("--- Email synchronization completed successfully. ---");
            return ResponseEntity.ok("Email synchronization completed successfully.");
        } catch (Exception e) {
            System.err.println("---!!! FAILED to sync emails in Controller !!!---");
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Failed to sync emails: " + e.getMessage());
        }
    }

    @GetMapping
    public Page<Email> getEmails(@AuthenticationPrincipal OAuth2User oauth2User, Pageable pageable) {
        User user = getAuthenticatedUser(oauth2User);
        return emailService.getEmailsForUser(user, pageable);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Email> getEmailById(@PathVariable String id) {
        return emailService.getEmailById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
}