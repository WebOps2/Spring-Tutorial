package com.example.demo.service;
import com.example.demo.domain.dto.TaskStatusSummaryDto;
import com.example.demo.domain.entity.TaskPriority;
import com.example.demo.domain.entity.TaskStatus;
import java.util.List;
import org.springframework.data.domain.Page;
import java.util.UUID;
import java.time.LocalDate;
import org.springframework.data.domain.Pageable;

import com.example.demo.domain.CreateProjectRequest;
import com.example.demo.domain.CreateTaskRequest;
import com.example.demo.domain.UpdateProjectRequest;
import com.example.demo.domain.UpdateTaskRequest;
import com.example.demo.domain.entity.Project;
import com.example.demo.domain.entity.Task;

public interface ProjectService {
    Project createProject(CreateProjectRequest request);
    Task addTaskToProject(UUID projectId, CreateTaskRequest request);
    Task addSubtaskToTask(UUID taskId, CreateTaskRequest request);
    Task updateSubtaskInTask(UUID taskId, UUID subtaskId, UpdateTaskRequest request);
    List<Task> getSubtasksByTaskId(UUID taskId, Pageable pageable);
    List<Task> getTasksByProjectId(UUID projectId, Pageable pageable);
    List<Project> getAllProjects();
    List<Project> getAllProjectsWithTasks();
    Task updateTaskInProject(UUID projectId, UUID taskId, UpdateTaskRequest request);
    Project updateProject(UUID projectId, UpdateProjectRequest request);
    List<Task> getTasksByPriority(TaskPriority priority);
    List<Task> getTasksByStatus(TaskStatus status);
    List<Task> getTasksByPriorityAndStatus(TaskPriority priority, TaskStatus status);
    List<Task> getTaskByTitle(String title);
    List<Task> getTasksByDateRange(UUID projectId, LocalDate startDate, LocalDate endDate);
    List<Task> getOverdueTasks(UUID projectId);
    List<Task> getTasksByTag(List<String> tagNames);
    List<TaskStatusSummaryDto> countTasksByStatus(UUID projectId);
    Page<Task> findTasks(
        UUID projectId,
        TaskStatus status,
        TaskPriority priority,
        String title,
        LocalDate startDate,
        LocalDate endDate,
        LocalDate createdFrom,
        Pageable pageable
    );
    void deleteTaskFromProject(UUID projectId, UUID taskId);
    void deleteProject(UUID projectId);
    void deleteSubtaskFromTask(UUID taskId, UUID subtaskId);

}
