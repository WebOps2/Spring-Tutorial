package com.example.demo.service;

import java.util.List;
import java.util.UUID;

import com.example.demo.domain.CreateTaskRequest;
import com.example.demo.domain.UpdateTaskRequest;
import com.example.demo.domain.entity.Task;

public interface TaskService {

    Task createTask(CreateTaskRequest request);
    Task addSubtask(UUID taskId, UUID subtaskId);
    Task updateSubtask(UUID taskId, UUID subtaskId, UpdateTaskRequest request);
    List<Task> listTasks();
    List<Task> listSubtasks(UUID taskId);
    Task updateTask(UUID id, UpdateTaskRequest request);
    void deleteTask(UUID id);
    void deleteTagFromTask(UUID taskId, UUID tagId);
    void deleteSubtask(UUID taskId, UUID subtaskId);
}
