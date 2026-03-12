package com.student.config;

public record ApiErrorResponse(
        String code,
        String message,
        String traceId
) {
}
