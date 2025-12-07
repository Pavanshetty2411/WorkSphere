package com.example.WorkSphere.model;

import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "workload_metrics")
public class WorkloadMetric {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;

    @Column(nullable = false)
    private LocalDate metricDate;

    private int emailsReceived;
    private int emailsSent;
    private int meetingsCount;
    private double calculatedWorkloadScore;
	public Long getId() {
		return id;
	}
	public void setId(Long id) {
		this.id = id;
	}
	public User getOwner() {
		return owner;
	}
	public void setOwner(User owner) {
		this.owner = owner;
	}
	public LocalDate getMetricDate() {
		return metricDate;
	}
	public void setMetricDate(LocalDate metricDate) {
		this.metricDate = metricDate;
	}
	public int getEmailsReceived() {
		return emailsReceived;
	}
	public void setEmailsReceived(int emailsReceived) {
		this.emailsReceived = emailsReceived;
	}
	public int getEmailsSent() {
		return emailsSent;
	}
	public void setEmailsSent(int emailsSent) {
		this.emailsSent = emailsSent;
	}
	public int getMeetingsCount() {
		return meetingsCount;
	}
	public void setMeetingsCount(int meetingsCount) {
		this.meetingsCount = meetingsCount;
	}
	public double getCalculatedWorkloadScore() {
		return calculatedWorkloadScore;
	}
	public void setCalculatedWorkloadScore(double calculatedWorkloadScore) {
		this.calculatedWorkloadScore = calculatedWorkloadScore;
	}

    // Getters and Setters
    
}