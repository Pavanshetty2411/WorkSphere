package com.example.WorkSphere.repositories;

import com.example.WorkSphere.model.PersistentTask;
import com.example.WorkSphere.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate; 
import java.util.List;

public interface PersistentTaskRepository extends JpaRepository<PersistentTask, Long> {

    // Finds all tasks that are not yet 100% complete
    List<PersistentTask> findByOwnerAndProgressLessThan(User owner, int progress);

    // Finds all tasks for a user
    List<PersistentTask> findByOwner(User owner);
    
    // --- NEW METHOD ---
    /**
     * Checks if a task with the given title already exists for the user.
     * @param owner The user.
     * @param title The task title.
     * @return True if a task with that title exists, false otherwise.
     */
    boolean existsByOwnerAndTitle(User owner, String title);
    // --- END NEW METHOD ---

    /**
     * Counts tasks for a user that were completed (progress=100) within a specific date range.
     * @param owner The user.
     *_ @param progress The progress to check for (e.g., 100).
     * @param startDate The start of the date range.
     * @param endDate The end of the date range.
     * @return The count of tasks.
     */
    long countByOwnerAndProgressAndCompletedDateBetween(User owner, int progress, LocalDate startDate, LocalDate endDate);
}