package com.target.ydbank.gateway.domain;

import org.springframework.util.AntPathMatcher;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 权限本地缓存快照，一次性装载权限资源与角色授权，避免逐请求访问 Redis。
 * <p>
 * 快照不可变，版本号变更时整体替换，保证校验期间数据一致。
 */
public final class PermissionSnapshot {

    private static final AntPathMatcher PATH_MATCHER = new AntPathMatcher();

    private static final PermissionSnapshot EMPTY =
            new PermissionSnapshot("", false, List.of(), Map.of());

    private final String version;
    private final boolean ready;
    private final List<ApiResource> resources;
    private final Map<String, Set<String>> rolePermissions;

    private PermissionSnapshot(String version,
                               boolean ready,
                               List<ApiResource> resources,
                               Map<String, Set<String>> rolePermissions) {
        this.version = version;
        this.ready = ready;
        this.resources = resources;
        this.rolePermissions = rolePermissions;
    }

    public static PermissionSnapshot empty() {
        return EMPTY;
    }

    public static PermissionSnapshot of(String version,
                                        List<ApiResource> resources,
                                        Map<String, Set<String>> rolePermissions) {
        // 是否就绪只看接口资源：资源为空时无法判定接口存在性，需降级放行而非全站 404
        boolean ready = !resources.isEmpty();
        return new PermissionSnapshot(version, ready,
                List.copyOf(resources), Map.copyOf(rolePermissions));
    }

    public String version() {
        return version;
    }

    /**
     * 权限缓存是否已装载。未装载时无法判定接口状态，网关降级放行并告警，
     * 避免配置中心缓存缺失导致全站不可用。
     */
    public boolean isReady() {
        return ready;
    }

    /**
     * 匹配请求对应的接口权限资源，多个模式命中时取最精确（最长）的一条。
     *
     * @return 未注册的接口返回 {@code null}
     */
    public ApiResource match(String httpMethod, String path) {
        ApiResource matched = null;
        int matchedLength = -1;
        for (ApiResource resource : resources) {
            if (!resource.methodMatched(httpMethod)) {
                continue;
            }
            if (!PATH_MATCHER.match(resource.pathPattern(), path)) {
                continue;
            }
            int length = resource.pathPattern().length();
            if (length > matchedLength) {
                matched = resource;
                matchedLength = length;
            }
        }
        return matched;
    }

    /** 角色已授权的权限码集合 */
    public Set<String> permissionsOf(String roleCode) {
        if (roleCode == null || roleCode.isBlank()) {
            return Set.of();
        }
        return rolePermissions.getOrDefault(roleCode, Set.of());
    }
}
