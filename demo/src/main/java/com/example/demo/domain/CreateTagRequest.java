package com.example.demo.domain;
import java.util.UUID;

public record CreateTagRequest(
    String name,
    UUID taskId
) {
}
