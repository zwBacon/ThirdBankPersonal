package com.target.ydbank.iam.dto;

/**
 * 令牌响应：刷新令牌时旧 refreshToken 立即失效，返回新的一对令牌。
 *
 * @param accessToken      accessToken
 * @param refreshToken     新的 refreshToken
 * @param tokenType        令牌类型，固定 Bearer
 * @param expiresIn        accessToken 有效期（秒）
 * @param refreshExpiresIn refreshToken 有效期（秒）
 */
public record TokenVO(
        String accessToken,
        String refreshToken,
        String tokenType,
        long expiresIn,
        long refreshExpiresIn) {
}
