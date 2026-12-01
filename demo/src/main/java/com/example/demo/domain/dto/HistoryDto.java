package com.example.demo.domain.dto;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record HistoryDto(
    UUID id,
    UUID taskId,
    Map<String, String> before,
    Map<String, String> after,
    Instant createdAt
) {
}
