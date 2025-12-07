package com.example.WorkSphere.model;

import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "persistent_tasks")
public class PersistentTask {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_id", nullable = false)
    @JsonBackReference("user-tasks")
    private User owner;

    @Column(nullable = false)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    // The email of the person who assigned the task, for notifications
    private String assignerEmail;

    // Stores progress as 0, 25, 50, 75, 100
    @Column(nullable = false, columnDefinition = "INT DEFAULT 0")
    private int progress = 0;

    private LocalDate dueDate;

    // --- NEW FIELD ---
    private LocalDate completedDate;
    // --- END NEW FIELD ---

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public User getOwner() { return owner; }
    public void setOwner(User owner) { this.owner = owner; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getAssignerEmail() { return assignerEmail; }
    public void setAssignerEmail(String assignerEmail) { this.assignerEmail = assignerEmail; }
    public int getProgress() { return progress; }
    public void setProgress(int progress) { this.progress = progress; }
    public LocalDate getDueDate() { return dueDate; }
    public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }
    
    // --- NEW GETTER/SETTER ---
    public LocalDate getCompletedDate() { return completedDate; }
    public void setCompletedDate(LocalDate completedDate) { this.completedDate = completedDate; }
}