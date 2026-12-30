package com.target.ydbank.iam.support;

/**
 * 当前调用者身份，来源网关签发的上下文请求头。
 *
 * @param userId     用户 ID
 * @param roleCode   主角色编码
 * @param superAdmin 是否超级管理员，按属性判定
 */
public record CurrentUser(Long userId, String roleCode, boolean superAdmin) {
}
