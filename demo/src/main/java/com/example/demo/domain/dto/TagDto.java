package com.example.demo.domain.dto;

import java.util.UUID;
import java.util.List;

public record TagDto(
    UUID id,
    String name,
    List<UUID> taskIds
) {
}
