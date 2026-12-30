package com.target.ydbank.iam.dto;

/**
 * 图形验证码响应。
 *
 * @param captchaKey    验证码标识，登录时回传
 * @param captchaImage  验证码图片，data URI（base64 PNG）
 * @param expireSeconds 有效期（秒）
 */
public record CaptchaVO(String captchaKey, String captchaImage, long expireSeconds) {
}
