package com.example.demo.service.impl;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.ArrayList;
import com.example.demo.domain.entity.Tag;

import org.springframework.data.domain.Sort;
import org.springframework.data.domain.Sort.Direction;
import org.springframework.stereotype.Service;

import com.example.demo.domain.CreateTaskRequest;
import com.example.demo.domain.UpdateTaskRequest;
import com.example.demo.domain.entity.Task;
import com.example.demo.domain.entity.TaskStatus;
import com.example.demo.exception.TaskNotFoundException;
import com.example.demo.repository.TaskRepository;
import com.example.demo.service.TaskService;
import com.example.demo.repository.TagRepository;


@Service
public class TaskServiceImpl implements TaskService {

    private final TaskRepository taskRepository;
    private final TagRepository tagRepository;

    public TaskServiceImpl(TaskRepository taskRepository, TagRepository tagRepository) {
        this.taskRepository = taskRepository;
        this.tagRepository = tagRepository;
    }

    @Override
    public Task createTask(CreateTaskRequest request) {
        Instant now = Instant.now();
        Task task = new Task(
            null,
            request.title(),
            request.description(),
            request.dueDate(),
            TaskStatus.OPEN,
            request.priority(),
            now,
            now
        );

        return taskRepository.save(task);
    }

    @Override
    public Task addSubtask(UUID taskId, UUID subtaskId) {
        Task task = taskRepository.findById(taskId).orElseThrow(() -> new TaskNotFoundException(taskId));
        Task subtask = taskRepository.findById(subtaskId).orElseThrow(() -> new TaskNotFoundException(subtaskId));
        task.addSubtask(subtask);
        taskRepository.save(subtask);
        return taskRepository.save(task);
    }

    @Override
    public Task updateSubtask(UUID taskId, UUID subtaskId, UpdateTaskRequest request) {
        return null;
    }

    @Override
    public List<Task> listTasks() {
        return taskRepository.findAll(Sort.by(Direction.DESC, "createdAt"));
    }

    @Override
    public List<Task> listSubtasks(UUID taskId) {
        return List.of();
    }

    @Override
    public Task updateTask(UUID id, UpdateTaskRequest request) {
        Task task = taskRepository.findById(id).orElseThrow(() -> new TaskNotFoundException(id));
        task.setTitle(request.title());
        task.setDescription(request.description());
        task.setDueDate(request.dueDate());
        task.setStatus(request.status());
        task.setPriority(request.priority());
        task.setUpdatedAt(Instant.now());
        return taskRepository.save(task);
    }

    @Override
    public void deleteTask(UUID id) {
        Task task = taskRepository.findById(id).orElseThrow(() -> new TaskNotFoundException(id));
        for (Tag tag : new ArrayList<>(task.getTags())) {
            task.removeTag(tag);

            if(tag.getTasks().isEmpty()) {
                tagRepository.delete(tag);
            }
        }
        taskRepository.delete(task);
    }

    @Override 
    public void deleteTagFromTask(UUID taskId, UUID tagId) {
        Task task = taskRepository.findById(taskId).orElseThrow(() -> new TaskNotFoundException(taskId));
        Tag tag = tagRepository.findById(tagId).orElseThrow(() -> new RuntimeException("Tag not found"));
        task.removeTag(tag);
        if(tag.getTasks().isEmpty()) {
            tagRepository.delete(tag);
        }
        taskRepository.save(task);
    }

    @Override
    public void deleteSubtask(UUID taskId, UUID subtaskId) {
        Task task = taskRepository.findById(taskId).orElseThrow(() -> new TaskNotFoundException(taskId));
        Task subtask = taskRepository.findById(subtaskId).orElseThrow(() -> new TaskNotFoundException(subtaskId));
        task.removeSubtask(subtask);
        taskRepository.save(subtask);
        taskRepository.save(task);
    }
}
