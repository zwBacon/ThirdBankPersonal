package com.target.ydbank.e2e.support;

/**
 * 端到端测试环境配置。
 * <p>
 * 所有项均可通过系统属性（-Dxxx）或环境变量（E2E_XXX）覆盖，便于本地与 CI 复用同一套用例。
 * 取值顺序：系统属性 → 环境变量 → 默认值。
 */
public final class E2eConfig {

    /** 网关地址：真实链路入口 */
    public static final String GATEWAY_URL = read("e2e.gatewayUrl", "E2E_GATEWAY_URL", "http://127.0.0.1:4080");

    /** 统一认证服务地址 */
    public static final String IAM_URL = read("e2e.iamUrl", "E2E_IAM_URL", "http://127.0.0.1:4081");

    /** 配置中心地址 */
    public static final String CONFIG_URL = read("e2e.configUrl", "E2E_CONFIG_URL", "http://127.0.0.1:4082");

    /** 产品中心地址 */
    public static final String PRODUCT_URL = read("e2e.productUrl", "E2E_PRODUCT_URL", "http://127.0.0.1:4083");

    /** 调用模式：gateway-经网关（默认） / direct-直连服务端口 */
    public static final String MODE = read("e2e.mode", "E2E_MODE", "gateway");

    /** 内置超级管理员用户名 */
    public static final String ADMIN_USERNAME = read("e2e.admin.username", "E2E_ADMIN_USERNAME", "admin");

    /** 内置超级管理员当前口令（已完成首登改密后的口令） */
    public static final String ADMIN_PASSWORD = read("e2e.admin.password", "E2E_ADMIN_PASSWORD", "E2eAdmin@123456");

    /** 内置账号初始口令（附录 D：admin/system 初始口令，首登须改密） */
    public static final String INITIAL_PASSWORD = read("e2e.initial.password", "E2E_INITIAL_PASSWORD",
            "Ydbank@123456");

    /** 首登改密后的测试统一口令，符合密码策略：8-20 位且含大写、小写、数字、符号 */
    public static final String CHANGED_PASSWORD = read("e2e.changed.password", "E2E_CHANGED_PASSWORD",
            "E2eUser@123456");

    /** Redis 地址：用于读取图形验证码原文（R-006 非超管登录必须校验验证码） */
    public static final String REDIS_HOST = read("e2e.redis.host", "E2E_REDIS_HOST", "127.0.0.1");

    /** Redis 端口 */
    public static final int REDIS_PORT = Integer.parseInt(read("e2e.redis.port", "E2E_REDIS_PORT", "6379"));

    /** Redis 口令，可空 */
    public static final String REDIS_PASSWORD = read("e2e.redis.password", "E2E_REDIS_PASSWORD", "");

    /** 统一认证库 JDBC 地址（跨库与审计验证用，可空：为空时跳过对应断言） */
    public static final String IAM_JDBC_URL = read("e2e.jdbc.iam", "E2E_IAM_JDBC_URL", "");

    /** 配置中心库 JDBC 地址 */
    public static final String CONFIG_JDBC_URL = read("e2e.jdbc.config", "E2E_CONFIG_JDBC_URL", "");

    /** 产品中心库 JDBC 地址 */
    public static final String PRODUCT_JDBC_URL = read("e2e.jdbc.product", "E2E_PRODUCT_JDBC_URL", "");

    /** 网关库 JDBC 地址 */
    public static final String GATEWAY_JDBC_URL = read("e2e.jdbc.gateway", "E2E_GATEWAY_JDBC_URL", "");

    /** 数据库用户名 */
    public static final String JDBC_USERNAME = read("e2e.jdbc.username", "E2E_JDBC_USERNAME", "postgres");

    /** 数据库口令 */
    public static final String JDBC_PASSWORD = read("e2e.jdbc.password", "E2E_JDBC_PASSWORD", "");

    /** 异步附件生成轮询超时（毫秒） */
    public static final long BATCH_TIMEOUT_MS = Long.parseLong(read("e2e.batch.timeoutMs", "E2E_BATCH_TIMEOUT_MS",
            "60000"));

    /** 超时扫描触发地址（批量调度平台或运维入口），为空表示环境未提供触发能力 */
    public static final String TIMEOUT_TRIGGER_URL = read("e2e.timeout.triggerUrl", "E2E_TIMEOUT_TRIGGER_URL", "");

    private E2eConfig() {
    }

    /**
     * 是否经网关调用。
     */
    public static boolean viaGateway() {
        return !"direct".equalsIgnoreCase(MODE);
    }

    private static String read(String property, String env, String defaultValue) {
        String value = System.getProperty(property);
        if (value == null || value.isBlank()) {
            value = System.getenv(env);
        }
        return value == null || value.isBlank() ? defaultValue : value.trim();
    }
}
