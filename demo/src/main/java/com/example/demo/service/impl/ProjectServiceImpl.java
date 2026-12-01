package com.example.demo.service.impl;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.UUID;
import com.example.demo.domain.entity.ProjectHistory;
import org.springframework.data.domain.Page;
// import org.hibernate.query.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.example.demo.domain.CreateProjectRequest;
import com.example.demo.domain.CreateTaskRequest;
import com.example.demo.domain.UpdateProjectRequest;
import com.example.demo.domain.UpdateTaskRequest;
import com.example.demo.domain.entity.Project;
import com.example.demo.domain.entity.Task;
import com.example.demo.domain.entity.TaskPriority;
import com.example.demo.domain.entity.TaskStatus;
import com.example.demo.exception.ProjectNotFoundException;
import com.example.demo.exception.TaskNotFoundException;
import com.example.demo.repository.ProjectRepository;
import com.example.demo.repository.TaskRepository;
import com.example.demo.repository.specification.TaskSpecifications;
import com.example.demo.domain.dto.TaskStatusSummaryDto;
import com.example.demo.service.ProjectService;

import jakarta.transaction.Transactional;

import java.util.Map;
import com.example.demo.repository.TaskChange;
import com.example.demo.repository.ProjectHistoryRepository;


@Service
public class ProjectServiceImpl implements ProjectService {
    private final ProjectRepository projectRepository;
    private final TaskRepository taskRepository;
    private final HistoryServiceImpl historyService;
    private final ProjectHistoryRepository historyRepository;
    public ProjectServiceImpl(ProjectRepository projectRepository, TaskRepository taskRepository, HistoryServiceImpl historyService, ProjectHistoryRepository historyRepository) {
        this.taskRepository = taskRepository;
        this.projectRepository = projectRepository;
        this.historyService = historyService;
        this.historyRepository = historyRepository;
    }

    @Override
    public Project createProject(CreateProjectRequest request) {
        Project project = new Project(
            null,
            request.name(),
            new ArrayList<Task>()
        );
        return projectRepository.save(project);
    }

    @Override
    @Transactional 
    public Task addTaskToProject(UUID projectId, CreateTaskRequest request) {
        Project project = projectRepository.findById(projectId)
            .orElseThrow(() -> new ProjectNotFoundException(projectId));
        // Map<String, String> before = historyService.snapshot(project);

        Map<String, String> before = new LinkedHashMap<>();
        before.put("title", null);
        before.put("description", null);
        before.put("status", null);
        before.put("priority", null);
        Task task = new Task(
            null,
            request.title(),
            request.description(),
            request.dueDate(),
            TaskStatus.OPEN,
            request.priority(),
            Instant.now(),
            Instant.now()
        );
        task.setProject(project);
        Task savedTask = taskRepository.save(task);
        Map<String, String> after = historyService.snapshot(task);
        ProjectHistory history = new ProjectHistory(
            UUID.randomUUID(),
            before, // before snapshot is empty as project snapshot is commented out
            after,
            Instant.now(),
            task
        );
        
        history.setTask(task);
        historyRepository.save(history);
        return savedTask;
    }

    @Override
    public Task addSubtaskToTask(UUID taskId, CreateTaskRequest request) {
        Task task = taskRepository.findById(taskId)
            .orElseThrow(() -> new TaskNotFoundException(taskId));
        Task subtask = new Task(
            null,
            request.title(),
            request.description(),
            request.dueDate(),
            TaskStatus.OPEN,
            request.priority(),
            Instant.now(),
            Instant.now()
        );
        subtask.setProject(task.getProject());
        task.addSubtask(subtask);
        return taskRepository.save(subtask);
    }

    @Override
    public Task updateSubtaskInTask(UUID taskId, UUID subtaskId, UpdateTaskRequest request) {
        Task task = taskRepository.findById(taskId)
            .orElseThrow(() -> new TaskNotFoundException(taskId));
        Task subtask = task.getSubtasks().stream().filter(t -> t.getId().equals(subtaskId)).findFirst()
            .orElseThrow(() -> new TaskNotFoundException(subtaskId));
        subtask.setTitle(request.title());
        subtask.setDescription(request.description());
        subtask.setDueDate(request.dueDate());
        subtask.setStatus(request.status());
        subtask.setPriority(request.priority());
        subtask.setUpdatedAt(Instant.now());
        return taskRepository.save(subtask);
    } 

    @Override
    public List<Task> getSubtasksByTaskId(UUID taskId, Pageable pageable) {
        if (!taskRepository.existsById(taskId)) {
            throw new TaskNotFoundException(taskId);
        }

        return taskRepository.findByParentId(taskId, pageable);
    }

    @Override
    public List<Project> getAllProjects() {
        return projectRepository.findAll();
    }

    @Override
    public List<Task> getTasksByProjectId(UUID projectId, Pageable pageable) {
        if (!projectRepository.existsById(projectId)) {
            throw new ProjectNotFoundException(projectId);
        }
        return taskRepository.findByProjectId(projectId, pageable);
    }

    @Override
    public List<Project> getAllProjectsWithTasks() {
        return projectRepository.findAllWithTasks();
    }

    @Override
    public Task updateTaskInProject(UUID projectId, UUID taskId, UpdateTaskRequest request) {
        Project project = projectRepository.findById(projectId)
            .orElseThrow(() -> new ProjectNotFoundException(projectId));
        Task task = project.getTasks().stream().filter(t -> t.getId().equals(taskId)).findFirst()
            .orElseThrow(() -> new TaskNotFoundException(taskId));
        
        Map<String, String> before = historyService.snapshot(task);
        Task savedTask = taskRepository.save(task);
        task.setTitle(request.title());
        task.setDescription(request.description());
        task.setDueDate(request.dueDate());
        task.setStatus(request.status());
        task.setPriority(request.priority());
        task.setUpdatedAt(Instant.now());

        Map<String, String> after = historyService.snapshot(task);
        ProjectHistory history = new ProjectHistory(
            UUID.randomUUID(),
            before,
            after,
            Instant.now(),
            task
        );
        history.setTask(task);
        historyRepository.save(history);
        return savedTask;
    }

    @Override
    public Project updateProject(UUID projectId, UpdateProjectRequest request) {
        Project project = projectRepository.findById(projectId)
            .orElseThrow(() -> new ProjectNotFoundException(projectId));
        project.setName(request.name());
        return projectRepository.save(project);
    }

    @Override
    public List<Task> getTasksByPriority(TaskPriority priority) {
        return taskRepository.findByPriority(priority);
    }

    @Override
    public List<Task> getTasksByStatus(TaskStatus status) {
        return taskRepository.findByStatus(status);
    }

    @Override 
    public List<Task> getTasksByPriorityAndStatus(TaskPriority priority, TaskStatus status) {
        return taskRepository.findByPriorityAndStatus(priority, status);
    }

    @Override
    public List<Task> getTaskByTitle(String title) {
        return taskRepository.findByTitle(title);
    }
    @Override
    public List<Task> getTasksByDateRange(UUID projectId, LocalDate startDate, LocalDate endDate) {
        

        if(startDate == null && endDate == null) {
            return taskRepository.findAll();
        } else if(startDate == null) {
            return taskRepository.findByProjectIdAndDueDateBefore(projectId, endDate);
        } else if(endDate == null) {
            return taskRepository.findByProjectIdAndDueDateAfter(projectId, startDate);
        }

        if (startDate.isAfter(endDate)) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "startDate must be on or before endDate"
            );
        }
        return taskRepository.findByProjectIdAndDueDateBetween(projectId, startDate, endDate);
    }   
    @Override
    public List<Task> getTasksByTag(List<String> tagNames) {
        return taskRepository.getTaskByTag(tagNames);
    }

    @Override
    public List<Task> getOverdueTasks(UUID projectId) {
        return taskRepository.findByProjectIdAndOverdue(projectId);
    }

    @Override
    public List<TaskStatusSummaryDto> countTasksByStatus(UUID projectId) {
        return taskRepository.countTasksByStatus(projectId);
    }

    @Override 
    public Page<Task> findTasks(
        UUID projectId,
        TaskStatus status,
        TaskPriority priority,
        String title,
        LocalDate startDate,
        LocalDate endDate,
        LocalDate createdFrom,
        Pageable pageable) {

        Specification<Task> spec =
                TaskSpecifications.belongsToProject(projectId);

        if (status != null) {
            spec = spec.and(TaskSpecifications.hasStatus(status));
        }

        if (priority != null) {
            spec = spec.and(TaskSpecifications.hasPriority(priority));
        }

        if (title != null && !title.isEmpty()) {
            spec = spec.and(TaskSpecifications.titleContainsText(title));
        }

        if(startDate != null) {
            spec = spec.and(TaskSpecifications.hasDueDateAfter(startDate));
        }
        if(endDate != null) {
            spec = spec.and(TaskSpecifications.hasDueDateBefore(endDate));
        }
        if(createdFrom != null) {
            spec = spec.and(TaskSpecifications.createdSince(createdFrom));
        }

        

        return taskRepository.findAll(spec, pageable);
    }   

    @Override
    public void deleteTaskFromProject(UUID projectId, UUID taskId) {
        Project project = projectRepository.findById(projectId)
            .orElseThrow(() -> new RuntimeException("Project not found"));
        Task task = project.getTasks().stream().filter(t -> t.getId().equals(taskId)).findFirst()
            .orElseThrow(() -> new TaskNotFoundException(taskId));
        project.getTasks().remove(task);
        taskRepository.delete(task);

    }

    @Override
    public void deleteProject(UUID projectId) {
        Project project = projectRepository.findById(projectId)
            .orElseThrow(() -> new ProjectNotFoundException(projectId));
        projectRepository.delete(project);
    }

    @Override
    public void deleteSubtaskFromTask(UUID taskId, UUID subtaskId) {
        Task task = taskRepository.findById(taskId)
            .orElseThrow(() -> new TaskNotFoundException(taskId));
        Task subtask = taskRepository.findById(subtaskId)
            .orElseThrow(() -> new TaskNotFoundException(subtaskId));
        task.removeSubtask(subtask);
    }
}
