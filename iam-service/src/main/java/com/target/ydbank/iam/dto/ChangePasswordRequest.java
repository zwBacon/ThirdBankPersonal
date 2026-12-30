package com.target.ydbank.iam.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * 首次登录改密 / 自助改密请求。
 * <p>
 * 首登时可携带受限令牌访问，用户中途退出后再次登录仍需填写原密码。
 *
 * @param username        用户名，须与当前登录用户一致
 * @param oldPassword     原密码
 * @param newPassword     新密码，须符合密码策略
 * @param confirmPassword 确认新密码
 */
public record ChangePasswordRequest(
        @NotBlank(message = "用户名不能为空") String username,
        @NotBlank(message = "原密码不能为空") String oldPassword,
        @NotBlank(message = "新密码不能为空") String newPassword,
        @NotBlank(message = "确认密码不能为空") String confirmPassword) {
}
