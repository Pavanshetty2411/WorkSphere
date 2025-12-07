package com.example.WorkSphere.repositories;

import java.time.LocalDate;
import java.util.List; // Import List
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.WorkSphere.model.DailyRoutine;
import com.example.WorkSphere.model.User;

public interface DailyRoutineRepository extends JpaRepository<DailyRoutine, Long> {
	/**
     * Finds a routine for a specific user on a specific date.
     */
    Optional<DailyRoutine> findByOwnerAndRoutineDate(User owner, LocalDate routineDate);
    
    /**
     * Finds all routines for a user within a given date range.
     */
    List<DailyRoutine> findAllByOwnerAndRoutineDateBetween(User owner, LocalDate startDate, LocalDate endDate);
}