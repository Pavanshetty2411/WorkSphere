package com.example.WorkSphere.controllers;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.core.Authentication; // Import Authentication
import org.springframework.security.core.context.SecurityContextHolder; // Import SecurityContextHolder (for safety fallback, though less likely needed now)
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;


import com.example.WorkSphere.model.ChatbotQueryDto;
import com.example.WorkSphere.model.ChatbotResponseDto; // Import DTO
import com.example.WorkSphere.model.User;
import com.example.WorkSphere.services.ChatLogServices;
import com.example.WorkSphere.services.UserSerives;

import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/chatbot")
public class ChatLogController {

    @Autowired private ChatLogServices chatbotService;
    @Autowired private UserSerives userService;

 
    private User getAuthenticatedUser(OAuth2User oauth2User) {
        String email = oauth2User.getAttribute("email");
        return userService.processOAuthPostLogin(oauth2User);
    }

    @PostMapping("/query")
    public Mono<ResponseEntity<ChatbotResponseDto>> processQuery(
            @AuthenticationPrincipal OAuth2User oauth2User, 
            Authentication authentication, 
            @RequestBody ChatbotQueryDto queryDto) {

        User user = getAuthenticatedUser(oauth2User);

        // Check if authentication object is valid (it should be in a secured endpoint)
        if (authentication == null || !authentication.isAuthenticated()) {
             System.err.println("Error: Authentication object is null or not authenticated in ChatLogController.");
             // Return an error response immediately wrapped in a Mono
             return Mono.just(ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                                          .body(new ChatbotResponseDto("Error: User authentication is missing.")));
        }


        // Pass the Authentication object to the service layer
        return chatbotService.processQuery(queryDto.getQuery(), user, authentication)
                .map(ResponseEntity::ok)
                .defaultIfEmpty(ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build()); // Handle empty Mono case
    }
}