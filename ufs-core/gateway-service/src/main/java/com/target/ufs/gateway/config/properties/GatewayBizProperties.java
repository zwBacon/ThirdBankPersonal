package com.target.ufs.gateway.config.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.util.ArrayList;
import java.util.List;

/**
 * 网关业务配置（{@code gateway.biz} 前缀）。
 *
 * <p>职责：集中管理网关白名单、限流、熔断、超时、透传 Header 等配置，
 * 禁止在代码中使用 {@code @Value} 散落读取。</p>
 *
 * <p>说明：JWT 相关配置独立在 {@link JwtProperties}（{@code gateway.biz.jwt}）。</p>
 *
 * @author ufs-core
 * @version 1.1.3
 */
@Data
@Validated
@ConfigurationProperties(prefix = "gateway.biz")
public class GatewayBizProperties {

    /** 鉴权开关（仅本地/测试临时关闭，生产禁止 false） */
    private Auth auth = new Auth();

    /** 鉴权白名单（Ant 风格路径） */
    private List<String> whitelist = new ArrayList<>();

    /** 限流配置 */
    private RateLimit rateLimit = new RateLimit();

    /** 熔断配置 */
    private CircuitBreaker circuitBreaker = new CircuitBreaker();

    /** 超时配置 */
    private Timeout timeout = new Timeout();

    /** 向下游透传的 Header 白名单 */
    private List<String> passThroughHeaders = new ArrayList<>();

    /**
     * 鉴权配置。
     */
    @Data
    public static class Auth {

        /** 是否启用 JWT 鉴权，默认 true；生产禁止改为 false */
        private boolean enabled = true;

        /** 关闭鉴权时注入的测试用户 ID（可选，仅 enabled=false 时生效） */
        private String mockUserId;

        /** 关闭鉴权时注入的测试用户名（可选，写入前会 UTF-8 URL 编码） */
        private String mockUserName;

        /** 关闭鉴权时注入的测试角色，逗号分隔（可选，如 ADMIN,USER） */
        private String mockUserRole;

        /** 关闭鉴权时注入的默认机构编码（v1.1.2 新增） */
        private String mockOrgCode = "ORG-HQ";

        /** 关闭鉴权时注入的默认权限列表（v1.1.3 新增，* 表示全通） */
        private String mockPermissions = "*";
    }

    /**
     * 限流配置。
     */
    @Data
    public static class RateLimit {

        /** 默认 QPS（令牌桶每秒补充数） */
        private int defaultQps = 100;

        /** 令牌桶容量（允许突发量） */
        private int burstCapacity = 200;
    }

    /**
     * 熔断配置。
     */
    @Data
    public static class CircuitBreaker {

        /** 失败率阈值（百分比） */
        private int failureRateThreshold = 50;

        /** 滑动窗口大小 */
        private int slidingWindowSize = 100;

        /** 熔断打开后等待时长（秒） */
        private int waitDurationSeconds = 10;
    }

    /**
     * 下游超时配置。
     *
     * <p>🔴 唯一来源：本配置是网关超时的唯一来源。
     * 通过 {@code HttpClientConfig} 编程式注入 Gateway 的
     * {@code HttpClientProperties}，禁止在 yml 中重复配置 httpclient 超时。</p>
     */
    @Data
    public static class Timeout {

        /** 连接超时（毫秒） */
        private int connectMs = 3000;

        /** 响应超时（毫秒） */
        private int responseMs = 10000;
    }
}
