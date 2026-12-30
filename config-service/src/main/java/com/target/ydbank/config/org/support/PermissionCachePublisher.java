package com.target.ydbank.config.org.support;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.Collection;

/**
 * 权限缓存发布：授权变更后刷新角色授权缓存、递增全局权限版本号并通知网关失效快照。
 * <p>
 * 依据《安全与认证》7.7、R-039；键与频道与 gateway-service {@code GatewayCacheKeys} 对齐：
 *
 * <pre>
 * ydbank:auth:permission:version  String  全局权限版本号（INCR 递增）
 * ydbank:auth:permission:channel  Pub/Sub 版本变更频道，消息体为新版本号
 * ydbank:auth:permission:role     Hash    field = roleCode，value = 权限码 JSON 数组
 * </pre>
 */
@Component
public class PermissionCachePublisher {

    /** 全局权限版本号 */
    public static final String VERSION_KEY = "ydbank:auth:permission:version";

    /** 权限版本变更发布订阅频道 */
    public static final String CHANNEL = "ydbank:auth:permission:channel";

    /** 角色权限码缓存 Hash */
    public static final String ROLE_HASH = "ydbank:auth:permission:role";

    private final StringRedisTemplate redisTemplate;

    private final ObjectMapper objectMapper;

    public PermissionCachePublisher(StringRedisTemplate redisTemplate, ObjectMapper objectMapper) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
    }

    /**
     * 刷新角色授权缓存并递增权限版本号：角色权限码以 JSON 数组写入 Hash。
     */
    public void publishRolePermissions(String roleCode, Collection<String> permissionCodes) {
        redisTemplate.<String, String>opsForHash().put(ROLE_HASH, roleCode, toJson(permissionCodes));
        bumpVersion();
    }

    /**
     * 移除角色授权缓存并递增权限版本号：角色停用或删除后关联用户立即失去该角色权限。
     */
    public void evictRole(String roleCode) {
        redisTemplate.<String, String>opsForHash().delete(ROLE_HASH, roleCode);
        bumpVersion();
    }

    /**
     * 递增全局权限版本号并发布到频道，网关收到后按版本号重载快照。
     */
    public void bumpVersion() {
        Long version = redisTemplate.opsForValue().increment(VERSION_KEY);
        redisTemplate.convertAndSend(CHANNEL, String.valueOf(version == null ? 0L : version));
    }

    private String toJson(Collection<String> permissionCodes) {
        try {
            return objectMapper.writeValueAsString(permissionCodes);
        } catch (JsonProcessingException ex) {
            throw new BizException(ErrorCode.SYSTEM_ERROR, ex);
        }
    }
}
