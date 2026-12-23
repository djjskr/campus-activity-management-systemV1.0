package com.example.campusactivity.common;

import java.time.LocalDateTime;

/**
 * 统一响应封装。
 *
 * @param code      0 表示成功，其余值对应 HTTP 状态语义
 * @param message   提示信息
 * @param data      业务数据
 * @param timestamp 响应时间
 */
public record Result<T>(int code, String message, T data, LocalDateTime timestamp) {

    public static <T> Result<T> success(T data) {
        return new Result<>(0, "success", data, LocalDateTime.now());
    }

    public static <T> Result<T> success(String message, T data) {
        return new Result<>(0, message, data, LocalDateTime.now());
    }

    public static <T> Result<T> success() {
        return new Result<>(0, "success", null, LocalDateTime.now());
    }

    public static <T> Result<T> successMessage(String message, T data) {
        return new Result<>(0, message, data, LocalDateTime.now());
    }

    public static <T> Result<T> error(int code, String message) {
        return new Result<>(code, message, null, LocalDateTime.now());
    }
}
