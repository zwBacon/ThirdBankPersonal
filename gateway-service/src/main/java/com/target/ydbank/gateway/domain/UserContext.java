package com.target.ydbank.gateway.domain;

import java.util.List;

/**
 * 网关解析出的当前登录用户上下文，对应《安全与认证》7.3 的令牌载荷。
 *
 * @param userId      用户 ID
 * @param username    用户名快照
 * @param roleCode    角色编码
 * @param superAdmin  是否超级管理员，按用户属性判定
 * @param moduleScopes 可管理模块范围
 * @param tokenId     令牌唯一标识（jti），用于黑名单校验
 * @param expireAt    令牌过期时间（毫秒时间戳）
 */
public record UserContext(Long userId,
                          String username,
                          String roleCode,
                          boolean superAdmin,
                          List<String> moduleScopes,
                          String tokenId,
                          long expireAt) {

    public UserContext {
        moduleScopes = moduleScopes == null ? List.of() : List.copyOf(moduleScopes);
    }

    /** 模块范围序列化，逗号分隔 */
    public String moduleScopesText() {
        return String.join(",", moduleScopes);
    }
}
