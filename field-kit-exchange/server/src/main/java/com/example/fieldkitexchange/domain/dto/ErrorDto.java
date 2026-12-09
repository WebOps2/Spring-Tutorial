package com.example.fieldkitexchange.domain.dto;

import java.util.List;

public record ErrorDto(int status, String code, String message, List<String> details) {
}
