package com.example.demo.service;
import java.util.List;
import java.util.UUID;
import java.util.Map;
import com.example.demo.domain.entity.ProjectHistory;
import com.example.demo.domain.entity.Task;
public interface TaskHistory {
    List<ProjectHistory> getTaskHistory(UUID projectId, UUID taskId);
    Map<String, String> snapshot(Task task);
}
