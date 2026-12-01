package com.example.demo.repository;

import com.example.demo.domain.entity.ProjectHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface ProjectHistoryRepository extends JpaRepository<ProjectHistory, UUID> {
    List<ProjectHistory> findByTask_IdOrderByChangedAtDesc(UUID taskId);
    
}
