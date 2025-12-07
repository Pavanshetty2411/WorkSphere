package com.example.WorkSphere.model;

import java.time.LocalDateTime;

//This is a simple class to carry data from the user to the controller.
public class CreateEventDto {
 private String title;
 private String description;
 private LocalDateTime startTime;
 private LocalDateTime endTime;
public String getTitle() {
	return title;
}
public void setTitle(String title) {
	this.title = title;
}
public String getDescription() {
	return description;
}
public void setDescription(String description) {
	this.description = description;
}
public LocalDateTime getStartTime() {
	return startTime;
}
public void setStartTime(LocalDateTime startTime) {
	this.startTime = startTime;
}
public LocalDateTime getEndTime() {
	return endTime;
}
public void setEndTime(LocalDateTime endTime) {
	this.endTime = endTime;
}

 // Add Getters and Setters for all fields...
 
}