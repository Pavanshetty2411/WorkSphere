package com.example.WorkSphere.model;

import java.time.LocalDate;
import java.util.Map;


public class WorkLoadstatsdto {
	private String period;
    private LocalDate startDate;
    private LocalDate endDate;
    private double workloadScore;
    private Map<String, Object> emailStats;
    private Map<String, Object> meetingStats;
    private Map<String, Object> taskStats;
	public String getPeriod() {
		return period;
	}
	public void setPeriod(String period) {
		this.period = period;
	}
	public LocalDate getStartDate() {
		return startDate;
	}
	public void setStartDate(LocalDate startDate) {
		this.startDate = startDate;
	}
	public LocalDate getEndDate() {
		return endDate;
	}
	public void setEndDate(LocalDate endDate) {
		this.endDate = endDate;
	}
	public double getWorkloadScore() {
		return workloadScore;
	}
	public void setWorkloadScore(double workloadScore) {
		this.workloadScore = workloadScore;
	}
	public Map<String, Object> getEmailStats() {
		return emailStats;
	}
	public void setEmailStats(Map<String, Object> emailStats) {
		this.emailStats = emailStats;
	}
	public Map<String, Object> getMeetingStats() {
		return meetingStats;
	}
	public void setMeetingStats(Map<String, Object> meetingStats) {
		this.meetingStats = meetingStats;
	}
	public Map<String, Object> getTaskStats() {
		return taskStats;
	}
	public void setTaskStats(Map<String, Object> taskStats) {
		this.taskStats = taskStats;
	}
    
    
}
