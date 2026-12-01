package com.example.demo.repository;

import java.time.Instant;
import java.util.UUID;
import java.util.Map;
public record TaskChange(
    UUID id,
    UUID taskId,
    Map<String, String> before,
    Map<String, String> after,
    Instant changedAt
) {}