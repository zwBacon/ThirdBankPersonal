package com.target.ydbank.iam.dto;

/**
 * 登出请求。
 *
 * @param refreshToken refreshToken，可选；登出时从 Redis 删除并结束会话
 */
public record LogoutRequest(String refreshToken) {
}
