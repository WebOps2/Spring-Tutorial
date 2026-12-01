package com.example.demo.domain.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateTagRequestDto(
    @NotBlank(message = "Tag name is required")
    @Size(max = 255, message = "Tag name must be less than 255 characters")
    String name,
    @NotNull(message = "Task id is required")
    UUID taskId
) {
}
