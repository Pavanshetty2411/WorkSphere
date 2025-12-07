package com.example.WorkSphere.model;

import java.util.Collections;
import java.util.Map;

public class ChatbotActionDto {

    private String intent; // e.g., "send_email", "create_event", "unknown", "reply"
    // MODIFIED: Changed value type from String to Object
    private Map<String, Object> entities; // e.g., {"recipient": "...", "_secondaryAction": {"intent": ...}}
    private String reply; // The natural language reply to show the user

    // Constructors
    public ChatbotActionDto() {
        this.entities = Collections.emptyMap();
        this.intent = "unknown";
        this.reply = "Sorry, I couldn't understand that.";
    }

    // MODIFIED: Changed parameter type from Map<String, String> to Map<String, Object>
    public ChatbotActionDto(String intent, Map<String, Object> entities, String reply) {
        this.intent = intent;
        this.entities = entities != null ? entities : Collections.emptyMap();
        this.reply = reply;
    }

    // Standard Getters and Setters
    public String getIntent() {
        return intent;
    }

    public void setIntent(String intent) {
        this.intent = intent;
    }

    // MODIFIED: Changed return type and field type
    public Map<String, Object> getEntities() {
        return entities;
    }

    // MODIFIED: Changed parameter type
    public void setEntities(Map<String, Object> entities) {
        this.entities = entities;
    }

    public String getReply() {
        return reply;
    }

    public void setReply(String reply) {
        this.reply = reply;
    }

    @Override
    public String toString() {
        // Basic toString, might need refinement if nested maps cause issues
        return "ChatbotActionDto{" +
               "intent='" + intent + '\'' +
               ", entities=" + entities + // This will call the map's toString
               ", reply='" + reply + '\'' +
               '}';
    }
}