package com.target.ydbank.e2e.support;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * 端到端 HTTP 客户端。
 * <p>
 * 默认经网关（{@link Scope#GATEWAY}）调用，最贴近真实链路；{@code E2E_MODE=direct} 时业务调用直连服务端口，
 * 便于在网关尚未注册接口权限资源的环境下验证业务链路（网关专属断言仍强制走网关）。
 */
public final class E2eApi {

    /** 幂等键请求头（R-035：写操作必须携带幂等键） */
    public static final String IDEMPOTENT_HEADER = "Idempotent-Key";

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private static final HttpClient CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    private E2eApi() {
    }

    /**
     * 调用目标。
     */
    public enum Scope {
        /** 强制经网关：认证、接口权限、上下文注入等网关行为断言 */
        GATEWAY,
        /** 统一认证服务 */
        IAM,
        /** 配置中心 */
        CONFIG,
        /** 产品中心 */
        PRODUCT
    }

    public static ApiResponse get(Scope scope, String path, String token) {
        return call(scope, "GET", path, null, token, null);
    }

    public static ApiResponse post(Scope scope, String path, Object body, String token, String idempotentKey) {
        return call(scope, "POST", path, body, token, idempotentKey);
    }

    public static ApiResponse put(Scope scope, String path, Object body, String token, String idempotentKey) {
        return call(scope, "PUT", path, body, token, idempotentKey);
    }

    public static ApiResponse delete(Scope scope, String path, String token, String idempotentKey) {
        return call(scope, "DELETE", path, null, token, idempotentKey);
    }

    /**
     * 执行调用。
     *
     * @param scope         目标作用域
     * @param method        HTTP 方法
     * @param path          以 / 开头的完整路径（含查询串）
     * @param body          请求体对象，可为 Map、JsonNode 或纯文本
     * @param token         accessToken，可空
     * @param idempotentKey 幂等键，写操作必填（R-035）
     */
    public static ApiResponse call(Scope scope, String method, String path, Object body, String token,
                                   String idempotentKey) {
        String baseUrl = baseUrl(scope);
        String url = baseUrl + path;
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(60))
                .header("Accept", "application/json");
        if (token != null && !token.isBlank()) {
            builder.header("Authorization", "Bearer " + token);
        }
        if (idempotentKey != null && !idempotentKey.isBlank()) {
            builder.header(IDEMPOTENT_HEADER, idempotentKey);
        }
        String payload = null;
        if (body instanceof String text) {
            payload = text.isBlank() ? null : text;
        } else if (body instanceof JsonNode node) {
            payload = node.isNull() ? null : node.toString();
        } else if (body != null) {
            payload = toJson(body);
        }
        if (payload == null) {
            builder.method(method, HttpRequest.BodyPublishers.noBody());
        } else {
            builder.header("Content-Type", "application/json;charset=UTF-8")
                    .method(method, HttpRequest.BodyPublishers.ofString(payload, StandardCharsets.UTF_8));
        }
        String requestLine = method + " " + url;
        try {
            HttpResponse<String> response = CLIENT.send(builder.build(),
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            return new ApiResponse(response.statusCode(), response.body(), parse(response.body()), requestLine);
        } catch (IOException ex) {
            throw new IllegalStateException("端到端调用失败：" + requestLine + "，原因：" + ex.getMessage(), ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("端到端调用被中断：" + requestLine, ex);
        }
    }

    /**
     * 作用域对应的基地址：GATEWAY 始终取网关，其余按 E2E_MODE 决定。
     */
    public static String baseUrl(Scope scope) {
        if (scope == Scope.GATEWAY || E2eConfig.viaGateway()) {
            return E2eConfig.GATEWAY_URL;
        }
        return switch (scope) {
            case IAM -> E2eConfig.IAM_URL;
            case CONFIG -> E2eConfig.CONFIG_URL;
            case PRODUCT -> E2eConfig.PRODUCT_URL;
            default -> E2eConfig.GATEWAY_URL;
        };
    }

    /**
     * 服务端口基地址（内部只读契约专用，禁止经网关对外开放）。
     */
    public static String productInternalBaseUrl() {
        return E2eConfig.PRODUCT_URL;
    }

    /**
     * 向绝对地址发起 GET 调用：用于服务间内部只读契约（禁止经网关对外开放）。
     */
    public static ApiResponse getUrl(String url) {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(60))
                .header("Accept", "application/json")
                .GET()
                .build();
        try {
            HttpResponse<String> response = CLIENT.send(request,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            return new ApiResponse(response.statusCode(), response.body(), parse(response.body()), "GET " + url);
        } catch (IOException ex) {
            throw new IllegalStateException("内部契约调用失败：GET " + url + "，原因：" + ex.getMessage(), ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("内部契约调用被中断：GET " + url, ex);
        }
    }

    /**
     * 向绝对地址发起 POST 调用：用于批量调度平台/运维入口触发超时扫描（非网关契约）。
     */
    public static ApiResponse postUrl(String url) {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(60))
                .POST(HttpRequest.BodyPublishers.noBody())
                .build();
        try {
            HttpResponse<String> response = CLIENT.send(request,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            return new ApiResponse(response.statusCode(), response.body(), parse(response.body()),
                    "POST " + url);
        } catch (IOException ex) {
            throw new IllegalStateException("触发调用失败：POST " + url + "，原因：" + ex.getMessage(), ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("触发调用被中断：POST " + url, ex);
        }
    }

    public static String toJson(Object value) {
        try {
            return MAPPER.writeValueAsString(value);
        } catch (IOException ex) {
            throw new IllegalStateException("请求体序列化失败", ex);
        }
    }

    /**
     * 生成幂等键：同一用例内每次写操作使用独立幂等键，重放时复用同一键验证幂等（R-035）。
     */
    public static String idem(String runId, String action, Object... parts) {
        StringBuilder builder = new StringBuilder(runId).append(':').append(action);
        for (Object part : parts) {
            builder.append(':').append(part);
        }
        return builder.toString();
    }

    private static JsonNode parse(String body) {
        if (body == null || body.isBlank()) {
            return null;
        }
        try {
            return MAPPER.readTree(body);
        } catch (IOException ex) {
            return null;
        }
    }
}
