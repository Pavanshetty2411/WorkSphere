package com.example.WorkSphere.repositories;

import com.example.WorkSphere.model.Email;
import com.example.WorkSphere.model.EmailCluster;
import com.example.WorkSphere.model.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List; // Import List
import java.util.Optional;

public interface EmailRepository extends JpaRepository<Email, String> {

    boolean existsByExternalMessageIdAndOwner(String externalMessageId, User owner);

    Optional<Email> findByExternalMessageIdAndOwner(String externalMessageId, User owner);

    long countByOwner(User owner);

    /**
     * Counts all emails for a user that were received within a specific time range.
     * @param owner The user.
     * @param startTime The start of the date range.
     * @param endTime The end of the date range.
     * @return The count of emails within the range.
     */
    long countByOwnerAndReceivedTimestampBetween(User owner, LocalDateTime startTime, LocalDateTime endTime);

    Page<Email> findByOwner(User owner, Pageable pageable);

    Page<Email> findByOwnerAndCluster(User owner, EmailCluster cluster, Pageable pageable);

    void deleteAllByCluster(EmailCluster cluster);

    /**
     * --- NEW METHOD ---
     * Finds a list of emails for a user where the sender string contains the given name.
     * @param owner The user.
     * @param sender The string to match against the sender (e.g., "John Doe").
     * @return A list of matching emails.
     */
    List<Email> findByOwnerAndSenderContainingIgnoreCase(User owner, String sender);
}