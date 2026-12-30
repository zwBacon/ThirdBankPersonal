package com.target.ydbank.iam.core.contract.dto;

/**
 * 密码重置命令：管理员与应急通道只能把密码重置为初始口令并置首登标志。
 *
 * @param initialPassword 初始密码，由配置中心加密存储
 */
public record PasswordResetCommand(String initialPassword) {
}
