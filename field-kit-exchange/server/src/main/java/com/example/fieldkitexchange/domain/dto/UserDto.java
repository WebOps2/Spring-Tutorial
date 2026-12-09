package com.example.fieldkitexchange.domain.dto;
import java.util.UUID;

import com.example.fieldkitexchange.domain.UserRole;

import java.time.Instant;
public record UserDto(
    UUID id,
    String email,
    String display_name,
    UserRole role,
    Instant created_at    
) {
    
}
