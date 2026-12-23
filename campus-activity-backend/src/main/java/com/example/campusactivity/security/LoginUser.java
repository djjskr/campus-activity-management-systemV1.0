package com.example.campusactivity.security;

/**
 * 放入 SecurityContext 的当前登录用户信息。
 */
public record LoginUser(Long id, String username, String realName, String role) {
}
