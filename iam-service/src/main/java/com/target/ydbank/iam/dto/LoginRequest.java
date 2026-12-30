package com.target.ydbank.iam.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * 登录请求。
 * <p>
 * 超级管理员免图形验证码，此时验证码字段可为空。
 *
 * @param username    用户名
 * @param password    密码明文，仅用于本次 BCrypt 比对，禁止落库或回显
 * @param captchaKey  验证码标识
 * @param captchaCode 验证码
 * @param deviceType  设备类型：WEB / APP / OTHER，缺省 WEB
 */
public record LoginRequest(
        @NotBlank(message = "用户名不能为空") String username,
        @NotBlank(message = "密码不能为空") String password,
        String captchaKey,
        String captchaCode,
        String deviceType) {
}
