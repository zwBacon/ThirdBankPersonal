package com.target.ufs.gateway.route;

import com.alibaba.cloud.nacos.NacosConfigManager;
import com.alibaba.nacos.api.config.listener.Listener;
import com.alibaba.nacos.api.exception.NacosException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.target.ufs.gateway.util.JsonUtils;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.event.RefreshRoutesEvent;
import org.springframework.cloud.gateway.route.RouteDefinition;
import org.springframework.cloud.gateway.route.RouteDefinitionWriter;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.ApplicationEventPublisherAware;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Executor;

/**
 * Nacos 动态路由服务。
 *
 * <p>职责：监听 Nacos Config 中的路由配置，增删改 {@link RouteDefinitionWriter}
 * 中的路由，并发布 {@link RefreshRoutesEvent} 触发 Gateway 刷新路由表，不重启网关。</p>
 *
 * <p><b>路由来源优先级（对齐 GATEWAY_SPEC 第 2 章）</b>：</p>
 * <ol>
 *     <li>Nacos Config {@code gateway-routes.json}：有有效配置时，由本类管理动态路由；</li>
 *     <li>{@code application.yml} {@code spring.cloud.gateway.routes}：Nacos 无配置时的
 *         静态兜底路由。</li>
 * </ol>
 *
 * <p><b>关键行为（v1.0.0 修复）</b>：</p>
 * <ul>
 *     <li>Nacos 配置为 {@code null} / 空串 / 空数组 / 解析失败时，<b>保留现有路由</b>
 *         （可能来自 {@code application.yml}），<b>不发布刷新事件</b>；</li>
 *     <li>仅当 Nacos 明确配置了至少 1 条路由时，才执行"删除旧路由 + 保存新路由 + 刷新"；</li>
 *     <li>这样保证"开发阶段 Nacos 未配置时，{@code application.yml} 静态路由不被覆盖"。</li>
 * </ul>
 *
 * <p><b>工作机制（配置有效时）</b>：</p>
 * <ol>
 *     <li>启动时通过 {@code getConfigAndSignListener} 一次完成"拉取当前配置 + 注册监听器"；</li>
 *     <li>解析 JSON 数组为 {@link RouteDefinition} 列表；</li>
 *     <li>与上次加载的 routeId 集合做差，删除已移除的路由；</li>
 *     <li>逐条 {@code writer.save(...)} 新增/覆盖；</li>
 *     <li>发布 {@link RefreshRoutesEvent}，Gateway 重建实时路由表。</li>
 * </ol>
 *
 * <p><b>Nacos 配置格式</b>：dataId = {@value #DEFAULT_DATA_ID}，group = {@value #DEFAULT_GROUP}，
 * 内容为 {@link RouteDefinition} 的 JSON 数组，示例：</p>
 * <pre>
 * [
 *   {
 *     "id": "product-center",
 *     "uri": "lb://bank-product-service",
 *     "predicates": [
 *       { "name": "Path", "args": { "_genkey_0": "/api/product-center/**" } }
 *     ],
 *     "filters": [ { "name": "StripPrefix", "args": { "_genkey_0": "2" } } ]
 *   }
 * ]
 * </pre>
 *
 * <p><b>注意</b>：本类运行在 Nacos 监听线程而非 Netty 事件循环，
 * {@code save/delete} 返回的 Mono 通过 {@code subscribe()} 异步执行；
 * 失败只记录日志，不影响网关主流程。</p>
 *
 * @author ufs-core
 * @version 1.0.0
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DynamicRouteService implements ApplicationEventPublisherAware {

    /** Nacos 路由配置 dataId，可在 Nacos 中修改 */
    private static final String DEFAULT_DATA_ID = "gateway-routes.json";

    /** Nacos 默认分组 */
    private static final String DEFAULT_GROUP = "DEFAULT_GROUP";

    /** 首次拉取配置超时（毫秒） */
    private static final long CONFIG_TIMEOUT_MS = 5000L;

    private final NacosConfigManager nacosConfigManager;

    private final RouteDefinitionWriter routeDefinitionWriter;

    /** Spring 事件发布器，由 {@link #setApplicationEventPublisher} 注入 */
    private ApplicationEventPublisher eventPublisher;

    /** 上一次加载成功的 routeId 集合，用于计算需删除的路由 */
    private final Set<String> loadedRouteIds = new HashSet<>();

    @Override
    public void setApplicationEventPublisher(ApplicationEventPublisher applicationEventPublisher) {
        this.eventPublisher = applicationEventPublisher;
    }

    /**
     * 启动时注册 Nacos 配置监听器，并立即加载一次路由。
     *
     * @throws NacosException Nacos 连接/配置拉取失败（由 Spring 启动流程终止）
     */
    @PostConstruct
    public void initRouteConfigListener() throws NacosException {
        String configInfo = nacosConfigManager.getConfigService()
                .getConfigAndSignListener(DEFAULT_DATA_ID, DEFAULT_GROUP, CONFIG_TIMEOUT_MS,
                        new Listener() {
                            @Override
                            public void receiveConfigInfo(String configInfo) {
                                refreshRoutes(configInfo);
                            }

                            @Override
                            public Executor getExecutor() {
                                return null;
                            }
                        });
        refreshRoutes(configInfo);
    }

    /**
     * 解析配置并刷新路由表。
     *
     * <p><b>空配置保护</b>：Nacos 配置为 null / blank / 空数组 / 解析失败时，
     * 保留现有路由（可能来自 {@code application.yml}），不刷新，
     * 避免动态路由把静态兜底路由清空。</p>
     *
     * @param configInfo Nacos 中的路由配置 JSON
     */
    private void refreshRoutes(String configInfo) {
        if (configInfo == null || configInfo.isBlank()) {
            log.warn("gateway routes config is empty, dataId={}, group={}, keep current routes "
                            + "(may come from application.yml)",
                    DEFAULT_DATA_ID, DEFAULT_GROUP);
            return;
        }

        List<RouteDefinition> routeDefinitions;
        try {
            routeDefinitions = JsonUtils.parse(configInfo, new TypeReference<List<RouteDefinition>>() {
            });
        } catch (RuntimeException e) {
            log.error("parse gateway routes config failed, dataId={}, keep current routes",
                    DEFAULT_DATA_ID, e);
            return;
        }

        if (routeDefinitions == null || routeDefinitions.isEmpty()) {
            log.warn("gateway routes config is empty array, dataId={}, keep current routes",
                    DEFAULT_DATA_ID);
            return;
        }

        Set<String> newRouteIds = new HashSet<>();
        for (RouteDefinition routeDefinition : routeDefinitions) {
            String routeId = routeDefinition.getId();
            if (routeId == null || routeId.isBlank()) {
                log.warn("skip route definition with blank id");
                continue;
            }
            newRouteIds.add(routeId);
            routeDefinitionWriter.save(Mono.just(routeDefinition))
                    .subscribe(null, error -> log.error("save route failed, routeId={}", routeId, error));
        }

        // 删除本次配置中已不存在的旧路由
        for (String oldRouteId : loadedRouteIds) {
            if (!newRouteIds.contains(oldRouteId)) {
                routeDefinitionWriter.delete(Mono.just(oldRouteId))
                        .subscribe(null, error -> log.error("delete route failed, routeId={}", oldRouteId, error));
            }
        }

        loadedRouteIds.clear();
        loadedRouteIds.addAll(newRouteIds);

        eventPublisher.publishEvent(new RefreshRoutesEvent(this));
        log.info("gateway routes refreshed from Nacos, routeIds={}", newRouteIds);
    }
}
