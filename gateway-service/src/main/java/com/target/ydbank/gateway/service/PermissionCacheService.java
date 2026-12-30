package com.target.ydbank.gateway.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.target.ydbank.gateway.domain.ApiResource;
import com.target.ydbank.gateway.domain.ApiResourcePayload;
import com.target.ydbank.gateway.domain.PermissionSnapshot;
import com.target.ydbank.gateway.support.GatewayCacheKeys;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import jakarta.annotation.Resource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.ReactiveRedisMessageListenerContainer;
import org.springframework.stereotype.Service;
import reactor.core.Disposable;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 权限缓存服务：从 Redis 读取权限资源与角色授权，装载为本地不可变快照；
 * 监听 Redis 发布订阅，权限版本号变更时整体重载，保证授权变更即时生效。
 */
@Service
public class PermissionCacheService {

    private static final Logger log = LoggerFactory.getLogger(PermissionCacheService.class);

    /** 缓存未就绪时的重载节流间隔，避免请求风暴打爆 Redis */
    private static final long REFRESH_THROTTLE_MS = 5_000L;

    private final ReactiveStringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    @Resource(name = "permissionMessageListenerContainer")
    private ReactiveRedisMessageListenerContainer listenerContainer;

    private volatile PermissionSnapshot snapshot = PermissionSnapshot.empty();
    private final AtomicLong lastRefreshAt = new AtomicLong(0L);
    private volatile Disposable subscription;

    public PermissionCacheService(ReactiveStringRedisTemplate redisTemplate, ObjectMapper objectMapper) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
    }

    @PostConstruct
    public void start() {
        subscription = listenerContainer
                .receive(ChannelTopic.of(GatewayCacheKeys.PERMISSION_CHANNEL))
                .publishOn(Schedulers.boundedElastic())
                .flatMap(message -> refresh()
                        .onErrorResume(ex -> {
                            log.warn("权限版本变更后重载缓存失败", ex);
                            return Mono.empty();
                        }))
                .subscribe(loaded -> log.info("权限缓存已按版本变更重载，version={}", loaded.version()),
                        ex -> log.error("权限版本变更订阅中断", ex));
        refresh().subscribe(loaded -> log.info("权限缓存初始化完成，version={}, ready={}",
                        loaded.version(), loaded.isReady()),
                ex -> log.error("权限缓存初始化失败，接口权限校验将降级放行", ex));
    }

    @PreDestroy
    public void stop() {
        if (subscription != null) {
            subscription.dispose();
        }
    }

    /**
     * 取当前权限快照；缓存未就绪时触发一次带节流的重载。
     */
    public Mono<PermissionSnapshot> current() {
        PermissionSnapshot current = snapshot;
        if (current.isReady()) {
            return Mono.just(current);
        }
        long now = System.currentTimeMillis();
        long last = lastRefreshAt.get();
        if (now - last < REFRESH_THROTTLE_MS || !lastRefreshAt.compareAndSet(last, now)) {
            return Mono.just(current);
        }
        return refresh().onErrorResume(ex -> {
            log.warn("权限缓存重载失败", ex);
            return Mono.just(snapshot);
        });
    }

    /**
     * 按版本号比对后重载快照，版本一致时直接复用本地快照。
     */
    public Mono<PermissionSnapshot> refresh() {
        return redisTemplate.opsForValue().get(GatewayCacheKeys.PERMISSION_VERSION)
                .defaultIfEmpty("")
                .flatMap(this::loadIfChanged);
    }

    private Mono<PermissionSnapshot> loadIfChanged(String version) {
        PermissionSnapshot current = snapshot;
        if (current.isReady() && current.version().equals(version)) {
            return Mono.just(current);
        }
        Mono<Map<String, String>> apiEntries = redisTemplate.<String, String>opsForHash()
                .entries(GatewayCacheKeys.PERMISSION_API_HASH)
                .collectMap(entry -> entry.getKey(), entry -> entry.getValue());
        Mono<Map<String, String>> roleEntries = redisTemplate.<String, String>opsForHash()
                .entries(GatewayCacheKeys.PERMISSION_ROLE_HASH)
                .collectMap(entry -> entry.getKey(), entry -> entry.getValue());
        return Mono.zip(apiEntries, roleEntries)
                .map(tuple -> build(version, tuple.getT1(), tuple.getT2()))
                .doOnNext(loaded -> snapshot = loaded);
    }

    private PermissionSnapshot build(String version,
                                     Map<String, String> apiEntries,
                                     Map<String, String> roleEntries) {
        List<ApiResource> resources = new ArrayList<>(apiEntries.size());
        apiEntries.forEach((key, value) -> {
            ApiResource resource = parseApiResource(key, value);
            if (resource != null) {
                resources.add(resource);
            }
        });
        Map<String, Set<String>> rolePermissions = new HashMap<>(roleEntries.size());
        roleEntries.forEach((roleCode, value) -> {
            Set<String> permissions = parsePermissionCodes(value);
            if (!permissions.isEmpty()) {
                rolePermissions.put(roleCode, permissions);
            }
        });
        if (resources.isEmpty()) {
            log.warn("权限资源缓存为空，接口权限校验将降级放行，请确认配置中心已发布权限资源");
        }
        return PermissionSnapshot.of(version, resources, rolePermissions);
    }

    private ApiResource parseApiResource(String key, String value) {
        try {
            String method = "*";
            String pathPattern = key;
            int splitIndex = key.indexOf(' ');
            if (splitIndex > 0) {
                method = key.substring(0, splitIndex).trim();
                pathPattern = key.substring(splitIndex + 1).trim();
            }
            ApiResourcePayload payload = objectMapper.readValue(value, ApiResourcePayload.class);
            return new ApiResource(method, pathPattern, payload.permCode(),
                    payload.apiName(), payload.status(), payload.moduleCode());
        } catch (Exception ex) {
            log.warn("接口权限资源解析失败，已跳过 key={}", key, ex);
            return null;
        }
    }

    private Set<String> parsePermissionCodes(String value) {
        try {
            return Set.of(objectMapper.readValue(value, String[].class));
        } catch (Exception ex) {
            log.warn("角色权限码解析失败，已跳过 value={}", value, ex);
            return Set.of();
        }
    }
}
