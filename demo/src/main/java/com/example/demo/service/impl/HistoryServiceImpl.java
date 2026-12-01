package com.example.demo.service.impl;
import org.springframework.transaction.annotation.Transactional;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.List;
import java.util.UUID;

import com.example.demo.domain.entity.Project;
import com.example.demo.domain.entity.ProjectHistory;
import com.example.demo.repository.ProjectRepository;
import com.example.demo.domain.entity.Task;
import com.example.demo.exception.ProjectNotFoundException;
import com.example.demo.exception.TaskNotFoundException;
import com.example.demo.service.TaskHistory;
import com.example.demo.domain.dto.HistoryDto;
import com.example.demo.repository.ProjectHistoryRepository;
import org.springframework.stereotype.Service;


@Service
public class HistoryServiceImpl implements TaskHistory {

    private final ProjectRepository projectRepository;
    private final ProjectHistoryRepository historyRepository;

    public HistoryServiceImpl(ProjectRepository projectRepository, ProjectHistoryRepository historyRepository) {
        this.projectRepository = projectRepository;
        this.historyRepository = historyRepository;
    }

    public Map<String, String> snapshot(Task task) {
    Map<String, String> values = new LinkedHashMap<>();
    values.put("title", task.getTitle());
    values.put("description", task.getDescription());
    values.put("status", task.getStatus().name());
    values.put("priority", task.getPriority().name());
    return values;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectHistory> getTaskHistory(UUID projectId, UUID taskId) {
        Project project = projectRepository.findById(projectId)
            .orElseThrow(() -> new ProjectNotFoundException(projectId));

        boolean belongsToProject = project.getTasks().stream()
            .anyMatch(task -> task.getId().equals(taskId));

        if (!belongsToProject) {
            throw new TaskNotFoundException(taskId);
        }

        return historyRepository.findByTask_IdOrderByChangedAtDesc(taskId);
    }

    // 
    
}
