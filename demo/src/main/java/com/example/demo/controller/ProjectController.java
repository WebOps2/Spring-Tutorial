package com.example.demo.controller;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.demo.Mapper.ProjectMapper;
import com.example.demo.Mapper.TaskMapper;
import com.example.demo.domain.CreateProjectRequest;
import com.example.demo.domain.CreateTaskRequest;
import com.example.demo.domain.UpdateProjectRequest;
import com.example.demo.domain.UpdateTaskRequest;
import com.example.demo.domain.dto.CreateProjectRequestDto;
import com.example.demo.domain.dto.CreateTaskRequestDto;
import com.example.demo.domain.dto.HistoryDto;
import com.example.demo.domain.entity.ProjectHistory;
import com.example.demo.domain.dto.ProjectDto;
import com.example.demo.domain.dto.TaskDto;
import com.example.demo.domain.dto.UpdateProjectRequestDto;
import com.example.demo.domain.dto.UpdateTaskRequestDto;
import com.example.demo.domain.entity.Project;
import com.example.demo.domain.entity.Task;
import com.example.demo.service.ProjectService;
import com.example.demo.domain.entity.TaskPriority;
import org.springframework.web.bind.annotation.RequestParam;
import com.example.demo.domain.entity.TaskStatus;
import java.time.LocalDate;
import jakarta.validation.Valid;
import com.example.demo.domain.dto.TaskStatusSummaryDto;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Page;

@RestController
@RequestMapping("/api/v1/projects")
public class ProjectController {

    private final ProjectService projectService;
    private final ProjectMapper projectMapper;
    private final TaskMapper taskMapper;
    public ProjectController(ProjectService projectService, ProjectMapper projectMapper, TaskMapper taskMapper) {
        this.projectService = projectService;
        this.projectMapper = projectMapper;
        this.taskMapper = taskMapper;
    }

    @PostMapping
    public ResponseEntity<ProjectDto> createProject(@Valid @RequestBody CreateProjectRequestDto createProjectRequestDto) {
        CreateProjectRequest createProjectRequest = projectMapper.fromDto(createProjectRequestDto);
        Project project = projectService.createProject(createProjectRequest);
        ProjectDto createdProjectDto = projectMapper.toDto(project);
        return new ResponseEntity<>(createdProjectDto, HttpStatus.CREATED);
    }

    @PostMapping("/{projectId}/tasks")
    public ResponseEntity<TaskDto> addTaskToProject(@PathVariable UUID projectId, @Valid @RequestBody CreateTaskRequestDto createTaskRequestDto) {
        CreateTaskRequest createTaskRequest = taskMapper.fromDto(createTaskRequestDto);
        Task task = projectService.addTaskToProject(projectId, createTaskRequest);
        TaskDto createdTaskDto = taskMapper.toDto(task);
        return new ResponseEntity<>(createdTaskDto, HttpStatus.CREATED);
    }

    @PostMapping("/{taskId}/subtasks")
    public ResponseEntity<TaskDto> addSubtaskToTask(@PathVariable UUID taskId, @Valid @RequestBody CreateTaskRequestDto createTaskRequestDto) {
        CreateTaskRequest createTaskRequest = taskMapper.fromDto(createTaskRequestDto);
        Task subtask = projectService.addSubtaskToTask(taskId, createTaskRequest);
        TaskDto createdSubtaskDto = taskMapper.toDto(subtask);
        return new ResponseEntity<>(createdSubtaskDto, HttpStatus.CREATED);
    }

    @GetMapping
    public ResponseEntity<List<ProjectDto>> getAllProjects() {
        List<Project> projects = projectService.getAllProjects();
        List<ProjectDto> projectDtos = projects.stream().map(projectMapper::toDto).toList();
        return new ResponseEntity<>(projectDtos, HttpStatus.OK);
    }

    @GetMapping("/with-tasks")
    public ResponseEntity<List<ProjectDto>> getAllProjectsWithTasks() {
        List<Project> projects = projectService.getAllProjectsWithTasks();
        List<ProjectDto> projectDtos = projects.stream().map(projectMapper::toDto).toList();
        return new ResponseEntity<>(projectDtos, HttpStatus.OK);
    }
    @GetMapping("/{projectId}/tasks")
    public ResponseEntity<List<TaskDto>> getTasksByProjectId(@PathVariable UUID projectId,
                                                            @RequestParam(required = false, defaultValue = "1") int page,
                                                            @RequestParam(required = false, defaultValue = "5") int size) {
        List<Task> tasks = projectService.getTasksByProjectId(projectId, PageRequest.of(page - 1, size));
        List<TaskDto> taskDtos = tasks.stream().map(taskMapper::toDto).toList();
        return new ResponseEntity<>(taskDtos, HttpStatus.OK);
    }

    @GetMapping("/{taskId}/subtasks")
    public ResponseEntity<List<TaskDto>> getSubtasksByTaskId(@PathVariable UUID taskId
                                                            , @RequestParam(required = false, defaultValue = "1") int page,
                                                            @RequestParam(required = false, defaultValue = "5") int size) {
        List<Task> subtasks = projectService.getSubtasksByTaskId(taskId, PageRequest.of(page - 1, size));
        List<TaskDto> subtaskDtos = subtasks.stream().map(taskMapper::toDto).toList();
        return new ResponseEntity<>(subtaskDtos, HttpStatus.OK);
    }
    @PutMapping("/{projectId}")
    public ResponseEntity<ProjectDto> updateProject(@PathVariable UUID projectId, @Valid @RequestBody UpdateProjectRequestDto updateProjectRequestDto) {
        UpdateProjectRequest updateProjectRequest = projectMapper.fromDto(updateProjectRequestDto);
        Project project = projectService.updateProject(projectId, updateProjectRequest);
        ProjectDto updatedProjectDto = projectMapper.toDto(project);
        return new ResponseEntity<>(updatedProjectDto, HttpStatus.OK);
    }
    @PutMapping("/{projectId}/tasks/{taskId}")
    public ResponseEntity<TaskDto> updateTaskInProject(@PathVariable UUID projectId, @PathVariable UUID taskId, @Valid @RequestBody UpdateTaskRequestDto updateTaskRequestDto) {
        UpdateTaskRequest updateTaskRequest = taskMapper.fromDto(updateTaskRequestDto);
        Task task = projectService.updateTaskInProject(projectId, taskId, updateTaskRequest);
        TaskDto updatedTaskDto = taskMapper.toDto(task);
        return new ResponseEntity<>(updatedTaskDto, HttpStatus.OK);
    }

    @PutMapping("/{taskId}/subtasks/{subtaskId}")
    public ResponseEntity<TaskDto> updateSubtaskInTask(@PathVariable UUID taskId, @PathVariable UUID subtaskId, @Valid @RequestBody UpdateTaskRequestDto updateTaskRequestDto) {
        UpdateTaskRequest updateTaskRequest = taskMapper.fromDto(updateTaskRequestDto);
        Task subtask = projectService.updateSubtaskInTask(taskId, subtaskId, updateTaskRequest);
        TaskDto updatedSubtaskDto = taskMapper.toDto(subtask);
        return new ResponseEntity<>(updatedSubtaskDto, HttpStatus.OK);
    }

    @GetMapping(value = "/tasks", params = "priority")
    public ResponseEntity<List<TaskDto>> getTasksByPriority(@RequestParam TaskPriority priority) {
        List<Task> tasks = projectService.getTasksByPriority(priority);
        List<TaskDto> taskDtos = tasks.stream().map(taskMapper::toDto).toList();
        return new ResponseEntity<>(taskDtos, HttpStatus.OK);
    }

    @GetMapping(value = "/tasks", params = "status")
    public ResponseEntity<List<TaskDto>> getTasksByStatus(@RequestParam TaskStatus status) {
        List<Task> tasks = projectService.getTasksByStatus(status);
        List<TaskDto> taskDtos = tasks.stream().map(taskMapper::toDto).toList();
        return new ResponseEntity<>(taskDtos, HttpStatus.OK);
    }

    @GetMapping(value = "/tasks", params = {"priority", "status"})
    public ResponseEntity<List<TaskDto>> getTasksByPriorityAndStatus(@RequestParam TaskPriority priority, @RequestParam TaskStatus status) {
        List<Task> tasks = projectService.getTasksByPriorityAndStatus(priority, status);
        List<TaskDto> taskDtos = tasks.stream().map(taskMapper::toDto).toList();
        return new ResponseEntity<>(taskDtos, HttpStatus.OK);
    }

    @GetMapping(value = "/tasks", params = "title")
    public ResponseEntity<List<TaskDto>> getTaskByTitle(@RequestParam String title) {
        List<Task> tasks = projectService.getTaskByTitle(title);
        List<TaskDto> taskDtos = tasks.stream().map(taskMapper::toDto).toList();
        return new ResponseEntity<>(taskDtos, HttpStatus.OK);
    }

    @GetMapping(value = "/{projectId}/tasks/dates")
    public ResponseEntity<List<TaskDto>> getTasksByDateRange(@PathVariable UUID projectId, @RequestParam(required = false) LocalDate startDate, @RequestParam(required = false) LocalDate endDate) {
        List<Task> tasks = projectService.getTasksByDateRange(projectId, startDate, endDate);
        List<TaskDto> taskDtos = tasks.stream().map(taskMapper::toDto).toList();
        return new ResponseEntity<>(taskDtos, HttpStatus.OK);
    }
    
    @GetMapping("/{projectId}/tasks/overdue")
    public ResponseEntity<List<TaskDto>> getOverdueTasks(@PathVariable UUID projectId) {
        List<Task> tasks = projectService.getOverdueTasks(projectId);
        List<TaskDto> taskDtos = tasks.stream().map(taskMapper::toDto).toList();
        return new ResponseEntity<>(taskDtos, HttpStatus.OK);
    }

    @GetMapping(value = "/tasks", params = "tag")
    public ResponseEntity<List<TaskDto>> getTasksByTag(@RequestParam("tag") List<String> tagNames) {
        List<Task> tasks = projectService.getTasksByTag(tagNames);
        List<TaskDto> taskDtos = tasks.stream().map(taskMapper::toDto).toList();
        return new ResponseEntity<>(taskDtos, HttpStatus.OK);
    }

    @GetMapping("/{projectId}/tasks/summary")
    public ResponseEntity<List<TaskStatusSummaryDto>> countTasksByStatus(@PathVariable UUID projectId) {
        List<TaskStatusSummaryDto> summary = projectService.countTasksByStatus(projectId);
        return new ResponseEntity<>(summary, HttpStatus.OK);
    }

    @GetMapping("/{projectId}/tasks/search")
    public ResponseEntity<Page<TaskDto>> findTasks(
        @PathVariable UUID projectId,
        @RequestParam(required = false) TaskStatus status,
        @RequestParam(required = false) TaskPriority priority,
        @RequestParam(required = false) String title,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate createdFrom,
        @RequestParam(required = false, defaultValue = "1") int page,
        @RequestParam(required = false, defaultValue = "50") int size
        ) {
        Pageable pageable = PageRequest.of(page - 1, size);
        Page<Task> tasks = projectService.findTasks(projectId, status, priority, title, startDate, endDate, createdFrom, pageable);
        Page<TaskDto> taskDtos = tasks.map(taskMapper::toDto);
        return new ResponseEntity<>(taskDtos, HttpStatus.OK);
    }

    
    
    @DeleteMapping("/{taskId}/subtasks/{subtaskId}")
    public ResponseEntity<Void> deleteSubtaskFromTask(@PathVariable UUID taskId, @PathVariable UUID subtaskId) {
        projectService.deleteSubtaskFromTask(taskId, subtaskId);
        return new ResponseEntity<>(HttpStatus.NO_CONTENT);
    }
    
    @DeleteMapping("/{projectId}")
    public ResponseEntity<Void> deleteProject(@PathVariable UUID projectId) {
        projectService.deleteProject(projectId);
        return new ResponseEntity<>(HttpStatus.NO_CONTENT);
    }
    @DeleteMapping("/{projectId}/tasks/{taskId}")
    public ResponseEntity<Void> deleteTaskFromProject(@PathVariable UUID projectId, @PathVariable UUID taskId) {
        projectService.deleteTaskFromProject(projectId, taskId);
        return new ResponseEntity<>(HttpStatus.NO_CONTENT);
    }
}
