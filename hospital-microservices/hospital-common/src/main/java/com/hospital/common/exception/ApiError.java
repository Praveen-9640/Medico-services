package com.hospital.common.exception;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.Map;

/** Uniform JSON error body returned by every service. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiError(String timestamp, int status, String error, String message,
                       String path, Map<String, String> errors) {

    public static ApiError of(int status, String error, String message, String path) {
        return new ApiError(Instant.now().toString(), status, error, message, path, null);
    }

    public static ApiError of(int status, String error, String message, String path,
                              Map<String, String> errors) {
        return new ApiError(Instant.now().toString(), status, error, message, path, errors);
    }
}
