package com.example.WorkSphere.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;

import com.fasterxml.jackson.annotation.JsonBackReference; // IMPORT THIS
import com.fasterxml.jackson.annotation.JsonManagedReference;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

@Entity
@Table(name = "daily_routines")
public class DailyRoutine {

	@Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

	@ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_id", nullable = false)
    @JsonBackReference("user-dailyRoutines") // ADDED NAME
    private User owner;

    @Column(nullable = false)
    private LocalDate routineDate;

    @Column(nullable = false)
    private LocalDateTime generatedTimestamp;

    @OneToMany(mappedBy = "routine", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @JsonManagedReference("routine-items") // ADDED NAME
    private Set<RoutineItem> items;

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

	public LocalDate getRoutineDate() {
		return routineDate;
	}

	public void setRoutineDate(LocalDate routineDate) {
		this.routineDate = routineDate;
	}

	public LocalDateTime getGeneratedTimestamp() {
		return generatedTimestamp;
	}

	public void setGeneratedTimestamp(LocalDateTime generatedTimestamp) {
		this.generatedTimestamp = generatedTimestamp;
	}

	public Set<RoutineItem> getItems() {
		return items;
	}

	public void setItems(Set<RoutineItem> items) {
		this.items = items;
	}
}