package com.library.shared.response;

import java.util.Map;

/**
 * The single response shape for every endpoint, success or failure.
 * {"statusCode": 200, "message": "OK", "data": {...}, "error": {}}
 */
public record ApiResponse<T>(int statusCode, String message, T data, Object error) {

    private static final Map<String, Object> EMPTY = Map.of();

    @SuppressWarnings("unchecked")
    public static <T> ApiResponse<T> ok(int statusCode, T data) {
        return new ApiResponse<>(statusCode, defaultMessage(statusCode), data == null ? (T) EMPTY : data, EMPTY);
    }

    public static <T> ApiResponse<T> ok(String message) {
        return ok(200, message);
    }

    @SuppressWarnings("unchecked")
    public static <T> ApiResponse<T> ok(int statusCode, String message) {
        return new ApiResponse<>(statusCode, message, (T) EMPTY, EMPTY);
    }

    @SuppressWarnings("unchecked")
    public static <T> ApiResponse<T> ok(int statusCode, String message, T data) {
        return new ApiResponse<>(statusCode, message, data == null ? (T) EMPTY : data, EMPTY);
    }

    @SuppressWarnings("unchecked")
    public static <T> ApiResponse<T> fail(int statusCode, String message) {
        return new ApiResponse<>(statusCode, message, (T) EMPTY, EMPTY);
    }

    @SuppressWarnings("unchecked")
    public static <T> ApiResponse<T> fail(int statusCode, String message, Object error) {
        return new ApiResponse<>(statusCode, message, (T) EMPTY, error == null ? EMPTY : error);
    }

    private static String defaultMessage(int statusCode) {
        return statusCode == 201 ? "Created" : "OK";
    }
}
