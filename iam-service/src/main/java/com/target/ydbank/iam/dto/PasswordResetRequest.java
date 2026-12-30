package com.target.ydbank.iam.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * 管理员重置密码请求：只可重置为初始口令并置首登标志，不可查询密码。
 *
 * @param targetUsername 目标用户名
 * @param remark         备注
 */
public record PasswordResetRequest(
        @NotBlank(message = "目标用户名不能为空") String targetUsername,
        String remark) {
}
