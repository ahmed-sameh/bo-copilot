package com.bo.request.exception;

public class BadRequestException extends RuntimeException {

    private final String field;
    private final String reason;

    public BadRequestException(String field, String reason, String message) {
        super(message);
        this.field = field;
        this.reason = reason;
    }

    public String getField() {
        return field;
    }

    public String getReason() {
        return reason;
    }

    public static BadRequestException missing(String field) {
        return new BadRequestException(field, "REQUIRED", field + " is required.");
    }

    public static BadRequestException invalid(String field, String reason, String message) {
        return new BadRequestException(field, "INVALID",field + " is invalid.");
    }
}
