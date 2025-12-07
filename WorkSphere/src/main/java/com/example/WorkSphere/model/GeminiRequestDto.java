package com.example.WorkSphere.model;

import java.util.List;
import java.util.Map;

public class GeminiRequestDto {
    private List<ContentDto> contents;
    private Map<String, String> generationConfig;

    // Getters and Setters
    public List<ContentDto> getContents() { return contents; }
    public void setContents(List<ContentDto> contents) { this.contents = contents; }
    public Map<String, String> getGenerationConfig() { return generationConfig; }
    public void setGenerationConfig(Map<String, String> generationConfig) { this.generationConfig = generationConfig; }
}
