package com.example.demo.domain.dto;
import com.example.demo.domain.entity.TaskStatus;

public record TaskStatusSummaryDto(
    TaskStatus status,
    long count
) {
    
}
