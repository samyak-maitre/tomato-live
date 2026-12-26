package com.tomatolive.config;

import java.time.Instant;
import java.util.Map;

public record ApiError(ErrorBody error) {
    public record ErrorBody(
            String code,
            String message,
            Map<String, Object> details,
            Instant timestamp
    ) {}

    public static ApiError of(String code, String message) {
        return new ApiError(new ErrorBody(code, message, Map.of(), Instant.now()));
    }

    public static ApiError of(String code, String message, Map<String, Object> details) {
        return new ApiError(new ErrorBody(code, message, details == null ? Map.of() : details, Instant.now()));
    }
}