package com.example.WorkSphere.repositories;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.WorkSphere.model.ChatLog;

public interface ChatLogRepository extends JpaRepository<ChatLog, Long> {

}
