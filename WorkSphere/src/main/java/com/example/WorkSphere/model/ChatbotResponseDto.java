package com.example.WorkSphere.model;

public class ChatbotResponseDto {
    private String response;

    public ChatbotResponseDto(String response) {
        this.response = response;
    }

    // Getter and Setter
    public String getResponse() {
        return response;
    }

    public void setResponse(String response) {
        this.response = response;
    }
}
