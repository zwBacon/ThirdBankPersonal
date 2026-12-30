package com.target.ydbank.config.org.support;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.util.List;

import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 权限缓存发布单元测试，覆盖 R-039（授权变更递增权限版本号并触发缓存失效）。
 */
@ExtendWith(MockitoExtension.class)
class PermissionCachePublisherTest {

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    @Mock
    private HashOperations<String, String, String> hashOperations;

    private PermissionCachePublisher publisher;

    @BeforeEach
    void setUp() {
        publisher = new PermissionCachePublisher(redisTemplate, new com.fasterxml.jackson.databind.ObjectMapper());
        lenient().when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        lenient().when(redisTemplate.<String, String>opsForHash()).thenReturn(hashOperations);
    }

    @Test
    @DisplayName("R-039 授权变更：写入角色权限码、递增版本号并发布版本消息")
    void publishShouldRefreshRoleCacheAndBumpVersion() {
        when(valueOperations.increment(PermissionCachePublisher.VERSION_KEY)).thenReturn(7L);

        publisher.publishRolePermissions("SYSTEM_ADMIN", List.of("CONFIG_ORG_CREATE", "CONFIG_ORG_QUERY"));

        verify(hashOperations).put(PermissionCachePublisher.ROLE_HASH, "SYSTEM_ADMIN",
                "[\"CONFIG_ORG_CREATE\",\"CONFIG_ORG_QUERY\"]");
        verify(valueOperations).increment(PermissionCachePublisher.VERSION_KEY);
        verify(redisTemplate).convertAndSend(PermissionCachePublisher.CHANNEL, "7");
    }

    @Test
    @DisplayName("R-039 角色停用或删除：移除角色授权缓存并递增版本号")
    void evictShouldRemoveRoleCacheAndBumpVersion() {
        when(valueOperations.increment(PermissionCachePublisher.VERSION_KEY)).thenReturn(8L);

        publisher.evictRole("SYSTEM_ADMIN");

        verify(hashOperations).delete(PermissionCachePublisher.ROLE_HASH, "SYSTEM_ADMIN");
        verify(valueOperations).increment(PermissionCachePublisher.VERSION_KEY);
        verify(redisTemplate).convertAndSend(PermissionCachePublisher.CHANNEL, "8");
    }
}
