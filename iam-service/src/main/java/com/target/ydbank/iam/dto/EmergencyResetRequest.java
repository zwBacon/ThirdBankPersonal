package com.target.ydbank.iam.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * 应急通道重置请求：超级管理员账号不可用时，系统管理员将其重置为初始口令并置首登标志。
 *
 * @param targetUsername 目标用户名，目标必须是超级管理员
 * @param reason         应急原因，全程审计并告警
 */
public record EmergencyResetRequest(
        @NotBlank(message = "目标用户名不能为空") String targetUsername,
        @NotBlank(message = "应急原因不能为空") String reason) {
}
