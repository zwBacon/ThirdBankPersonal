package com.target.ydbank.iam.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * 令牌刷新请求。
 *
 * @param refreshToken 登录或上次刷新返回的 refreshToken
 */
public record RefreshTokenRequest(@NotBlank(message = "refreshToken 不能为空") String refreshToken) {
}
