package com.student.config;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.UUID;

@Component
public class ApiErrorResponseFactory {

    public ApiErrorResponse build(HttpStatusCode statusCode, String message, HttpServletRequest request) {
        HttpStatus status = HttpStatus.resolve(statusCode.value());
        String code = toCode(status);
        String safeMessage = StringUtils.hasText(message)
                ? message
                : (status == null ? "服务器内部错误" : status.getReasonPhrase());
        Object traceId = request == null ? null : request.getAttribute(TraceIdFilter.TRACE_ID_ATTR);
        String traceIdValue = traceId == null ? UUID.randomUUID().toString() : String.valueOf(traceId);
        return new ApiErrorResponse(code, safeMessage, traceIdValue);
    }

    private String toCode(HttpStatus status) {
        if (status == null) {
            return "INTERNAL_ERROR";
        }
        if (status.is5xxServerError()) {
            return "INTERNAL_ERROR";
        }
        return switch (status) {
            case BAD_REQUEST -> "BAD_REQUEST";
            case UNAUTHORIZED -> "UNAUTHORIZED";
            case FORBIDDEN -> "FORBIDDEN";
            case NOT_FOUND -> "NOT_FOUND";
            case METHOD_NOT_ALLOWED -> "METHOD_NOT_ALLOWED";
            case CONFLICT -> "CONFLICT";
            default -> status.name();
        };
    }
}
