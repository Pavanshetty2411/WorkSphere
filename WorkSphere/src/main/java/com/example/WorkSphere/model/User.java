package com.example.WorkSphere.model;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;
import com.fasterxml.jackson.annotation.JsonManagedReference;

@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false)
    private String fullName;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(columnDefinition = "TEXT")
    private String googleRefreshToken;

    @Column(nullable = false)
    private LocalTime preferredRoutineStartTime;

    @Column(nullable = false, columnDefinition = "BOOLEAN DEFAULT FALSE")
    private boolean isProfileComplete = false;
    
    private String workingCompany;
    private String position;
    private LocalDate dateOfBirth;
    private String phoneNumber;

    @OneToMany(mappedBy = "owner", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonManagedReference("user-emails")
    private Set<Email> emails;

    @OneToMany(mappedBy = "owner", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonManagedReference("user-calendarEvents")
    private Set<CalendarEvent> calendarEvents;

    @OneToMany(mappedBy = "owner", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonManagedReference("user-dailyRoutines")
    private Set<DailyRoutine> dailyRoutines;

    // --- NEW RELATIONSHIP ---
    @OneToMany(mappedBy = "owner", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonManagedReference("user-tasks")
    private Set<PersistentTask> persistentTasks;
    // --- END NEW RELATIONSHIP ---

	public String getId() {
		return id;
	}

	public void setId(String id) {
		this.id = id;
	}

	public String getFullName() {
		return fullName;
	}

	public void setFullName(String fullName) {
		this.fullName = fullName;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public String getGoogleRefreshToken() {
		return googleRefreshToken;
	}

	public void setGoogleRefreshToken(String googleRefreshToken) {
		this.googleRefreshToken = googleRefreshToken;
	}

	public LocalTime getPreferredRoutineStartTime() {
		return preferredRoutineStartTime;
	}

	public void setPreferredRoutineStartTime(LocalTime preferredRoutineStartTime) {
		this.preferredRoutineStartTime = preferredRoutineStartTime;
	}

	public boolean isProfileComplete() {
		return isProfileComplete;
	}

	public void setProfileComplete(boolean isProfileComplete) {
		this.isProfileComplete = isProfileComplete;
	}
    
    public String getWorkingCompany() {
        return workingCompany;
    }

    public void setWorkingCompany(String workingCompany) {
        this.workingCompany = workingCompany;
    }

    public String getPosition() {
        return position;
    }

    public void setPosition(String position) {
        this.position = position;
    }

    public LocalDate getDateOfBirth() {
        return dateOfBirth;
    }

    public void setDateOfBirth(LocalDate dateOfBirth) {
        this.dateOfBirth = dateOfBirth;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

	public Set<Email> getEmails() {
		return emails;
	}

	public void setEmails(Set<Email> emails) {
		this.emails = emails;
	}

	public Set<CalendarEvent> getCalendarEvents() {
		return calendarEvents;
	}

	public void setCalendarEvents(Set<CalendarEvent> calendarEvents) {
		this.calendarEvents = calendarEvents;
	}

	public Set<DailyRoutine> getDailyRoutines() {
		return dailyRoutines;
	}

	public void setDailyRoutines(Set<DailyRoutine> dailyRoutines) {
		this.dailyRoutines = dailyRoutines;
	}

    // --- NEW GETTER/SETTER ---
    public Set<PersistentTask> getPersistentTasks() {
        return persistentTasks;
    }

    public void setPersistentTasks(Set<PersistentTask> persistentTasks) {
        this.persistentTasks = persistentTasks;
    }
}