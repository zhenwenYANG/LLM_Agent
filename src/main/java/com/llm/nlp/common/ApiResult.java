package com.llm.nlp.common;

import lombok.Data;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

@Data
public class ApiResult<T> {
    private int code;
    private T data;
    private String timestamp;
    private String message;

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public ApiResult() {
        this.timestamp = LocalDateTime.ofInstant(Instant.now(), ZoneId.systemDefault()).format(FORMATTER);
    }

    public ApiResult(int code, T data, String message) {
        this.code = code;
        this.data = data;
        this.message = message;
        this.timestamp = LocalDateTime.ofInstant(Instant.now(), ZoneId.systemDefault()).format(FORMATTER);
    }

    public static <T> ApiResult<T> success(T data) {
        return new ApiResult<>(200, data, "success");
    }

    public static <T> ApiResult<T> success(T data, String message) {
        return new ApiResult<>(200, data, message);
    }

    public static <T> ApiResult<T> error(int code, String message) {
        return new ApiResult<>(code, null, message);
    }

    public static <T> ApiResult<T> error(String message) {
        return new ApiResult<>(500, null, message);
    }
} 