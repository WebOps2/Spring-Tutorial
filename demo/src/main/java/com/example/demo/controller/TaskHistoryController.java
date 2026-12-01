package com.example.demo.controller;

import com.example.demo.service.TaskHistory;
import com.example.demo.domain.entity.ProjectHistory;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import java.util.List;
import java.util.UUID;

import com.example.demo.Mapper.HistoryMapper;
import com.example.demo.domain.dto.HistoryDto;
import java.util.stream.Collectors;

@RestController
@RequestMapping("api/v1/projects")
public class TaskHistoryController {

    private final TaskHistory historyService;
    private final HistoryMapper historyMapper;

    public TaskHistoryController(TaskHistory historyService, HistoryMapper historyMapper) {
        this.historyService = historyService;
        this.historyMapper = historyMapper;
    }

    @GetMapping("/{projectId}/tasks/{taskId}/history")
    public ResponseEntity<List<HistoryDto>> getTaskHistory(
        @PathVariable UUID projectId,
        @PathVariable UUID taskId
    ) {

        List<ProjectHistory> history = historyService.getTaskHistory(projectId, taskId);
        List<HistoryDto> historyDto = history.stream()
            .map(historyMapper::toDto)
            .collect(Collectors.toList());
        return new ResponseEntity<>(historyDto, HttpStatus.OK);
    }
}
