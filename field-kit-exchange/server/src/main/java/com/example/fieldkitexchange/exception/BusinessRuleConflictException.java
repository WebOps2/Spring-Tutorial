package com.example.fieldkitexchange.exception;

public class BusinessRuleConflictException extends RuntimeException {

    private final String code;

    public BusinessRuleConflictException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
