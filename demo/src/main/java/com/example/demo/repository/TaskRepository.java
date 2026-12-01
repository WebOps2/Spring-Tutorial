package com.example.demo.repository;
import com.example.demo.domain.dto.TaskStatusSummaryDto;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import com.example.demo.domain.entity.Task;
import com.example.demo.domain.entity.TaskPriority;
import com.example.demo.domain.entity.TaskStatus;

@Repository
public interface TaskRepository extends JpaRepository<Task, UUID>, JpaSpecificationExecutor<Task> {
    List<Task> findByPriority(TaskPriority priority);
    List<Task> findByStatus(TaskStatus status);
    List<Task> findByPriorityAndStatus(
    TaskPriority priority, TaskStatus status);  
    List<Task> findByTitle(String title);
    List<Task> findByProjectIdAndDueDateAfter(UUID projectId, LocalDate startDate);
    List<Task> findByProjectIdAndDueDateBefore(UUID projectId, LocalDate endDate);
    List<Task> findByProjectIdAndDueDateBetween(UUID projectId, LocalDate startDate, LocalDate endDate);
    @Query("""
    SELECT t FROM Task t
    WHERE t.project.id = :projectId
      AND t.dueDate < CURRENT_DATE
      AND t.status <> 'COMPLETE'
    ORDER BY t.dueDate ASC
    """)
    List<Task> findByProjectIdAndOverdue(UUID projectId);

    List<Task> findByProjectId(UUID projectId, Pageable pageable);
    List<Task> findByParentId(UUID taskId, Pageable pageable);
    @Query("""
    SELECT t FROM Task t
    JOIN t.tags tag
    WHERE tag.name IN :tagNames
    """)
    List<Task> getTaskByTag(List<String> tagNames);
    @Query("""
    SELECT new com.example.demo.domain.dto.TaskStatusSummaryDto(t.status, COUNT(t))
    FROM Task t
    WHERE t.project.id = :projectId
    GROUP BY t.status
    """)
    List<TaskStatusSummaryDto> countTasksByStatus(UUID projectId);
    
}
  