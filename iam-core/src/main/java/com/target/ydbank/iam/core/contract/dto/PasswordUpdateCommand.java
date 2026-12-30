package com.target.ydbank.iam.core.contract.dto;

/**
 * 密码更新命令：首登改密与自助改密时，由 iam-service 传入 BCrypt 哈希落库。
 * <p>
 * 服务间只传递哈希，禁止传递密码明文。
 *
 * @param passwordHash BCrypt 密码哈希
 */
public record PasswordUpdateCommand(String passwordHash) {
}
