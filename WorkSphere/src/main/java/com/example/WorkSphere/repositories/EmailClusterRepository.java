package com.example.WorkSphere.repositories;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.WorkSphere.model.EmailCluster;
import com.example.WorkSphere.model.User;

public interface EmailClusterRepository extends JpaRepository<EmailCluster, Long> {
    // Finds a specific cluster by its name for a given user.
    Optional<EmailCluster> findByNameAndOwner(String name, User owner);

    // Finds all clusters created by a specific user.
    List<EmailCluster> findAllByOwner(User owner);
}
