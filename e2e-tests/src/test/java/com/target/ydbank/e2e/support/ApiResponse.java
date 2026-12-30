package com.target.ydbank.e2e.support;

import com.fasterxml.jackson.databind.JsonNode;

/**
 * 端到端调用响应：保留 HTTP 状态码、原始报文与解析后的统一响应体。
 * <p>
 * 依据《全局规约》：业务响应统一 {@code code=200} 表示成功；网关拦截使用 HTTP 401/403/404/423。
 */
public final class ApiResponse {

    private final int httpStatus;

    private final String rawBody;

    private final JsonNode json;

    private final String requestLine;

    public ApiResponse(int httpStatus, String rawBody, JsonNode json, String requestLine) {
        this.httpStatus = httpStatus;
        this.rawBody = rawBody;
        this.json = json;
        this.requestLine = requestLine;
    }

    public int httpStatus() {
        return httpStatus;
    }

    public String rawBody() {
        return rawBody;
    }

    public JsonNode json() {
        return json;
    }

    public String requestLine() {
        return requestLine;
    }

    /**
     * 业务响应码；非标准响应体返回 -1。
     */
    public int code() {
        return json != null && json.has("code") ? json.get("code").asInt() : -1;
    }

    /**
     * 业务响应消息。
     */
    public String message() {
        return json != null && json.has("msg") ? json.get("msg").asText("") : rawBody;
    }

    /**
     * 链路追踪号，用于定位日志。
     */
    public String traceId() {
        return json != null && json.has("traceId") ? json.get("traceId").asText("") : "";
    }

    /**
     * 业务数据节点；无数据时返回 MissingNode（避免调用方判空）。
     */
    public JsonNode data() {
        return json == null ? com.fasterxml.jackson.databind.node.MissingNode.getInstance()
                : json.path("data");
    }

    public boolean isOk() {
        return httpStatus == 200 && code() == 200;
    }

    /**
     * 响应摘要，供断言失败时输出可定位的上下文。
     */
    public String describe() {
        String body = rawBody == null ? "" : rawBody;
        if (body.length() > 800) {
            body = body.substring(0, 800) + "...";
        }
        return String.format("请求=%s，HTTP=%d，code=%d，msg=%s，traceId=%s，响应体=%s",
                requestLine, httpStatus, code(), message(), traceId(), body);
    }
}
