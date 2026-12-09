package com.example.fieldkitexchange.controller;

import java.util.List;
import java.util.stream.Stream;

import com.example.fieldkitexchange.domain.dto.ErrorDto;
import com.example.fieldkitexchange.exception.BusinessRuleConflictException;
import com.example.fieldkitexchange.exception.ResourceNotFoundException;
import com.example.fieldkitexchange.exception.UnauthorizedException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(UnauthorizedException.class)
    public ResponseEntity<ErrorDto> handleUnauthorized(UnauthorizedException exception) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(new ErrorDto(
                HttpStatus.UNAUTHORIZED.value(), "UNAUTHORIZED", exception.getMessage(), List.of()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorDto> handleValidation(MethodArgumentNotValidException exception) {
        // Keep all validation messages, including constraints on the whole request.
        List<String> details = Stream.concat(
                exception.getBindingResult().getFieldErrors().stream()
                        .map(error -> error.getField() + ": " + error.getDefaultMessage()),
                exception.getBindingResult().getGlobalErrors().stream()
                        .map(error -> error.getDefaultMessage()))
                .sorted()
                .toList();

        return ResponseEntity.badRequest().body(new ErrorDto(
                HttpStatus.BAD_REQUEST.value(), "VALIDATION_ERROR",
                "Request validation failed", details));
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorDto> handleNotFound(ResourceNotFoundException exception) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ErrorDto(
                HttpStatus.NOT_FOUND.value(), "NOT_FOUND", exception.getMessage(), List.of()));
    }

    @ExceptionHandler(BusinessRuleConflictException.class)
    public ResponseEntity<ErrorDto> handleConflict(BusinessRuleConflictException exception) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new ErrorDto(
                HttpStatus.CONFLICT.value(), exception.getCode(), exception.getMessage(), List.of()));
    }
}
