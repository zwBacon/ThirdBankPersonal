package com.target.ydbank.iam.core;

import org.slf4j.MDC;

import java.util.UUID;
import java.util.function.Supplier;

/**
 * traceId 生成与透传工具。traceId 由网关生成，经请求头全链路透传。
 */
public final class TraceIdUtil {

    /** 全链路透传请求头 */
    public static final String TRACE_ID_HEADER = "X-Trace-Id";

    /** 日志 MDC 键 */
    public static final String TRACE_ID_MDC_KEY = "traceId";

    private TraceIdUtil() {
    }

    /**
     * 生成 32 位无连字符 traceId。
     */
    public static String generate() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    public static String getTraceId() {
        return MDC.get(TRACE_ID_MDC_KEY);
    }

    /**
     * 取当前 traceId，不存在时生成并写入 MDC。
     */
    public static String currentOrCreate() {
        String traceId = MDC.get(TRACE_ID_MDC_KEY);
        if (traceId == null || traceId.isBlank()) {
            traceId = generate();
            MDC.put(TRACE_ID_MDC_KEY, traceId);
        }
        return traceId;
    }

    /**
     * 优先沿用上游传入的 traceId，缺失时新建。
     */
    public static String init(String incomingTraceId) {
        String traceId = (incomingTraceId == null || incomingTraceId.isBlank())
                ? generate()
                : incomingTraceId;
        MDC.put(TRACE_ID_MDC_KEY, traceId);
        return traceId;
    }

    public static void clear() {
        MDC.remove(TRACE_ID_MDC_KEY);
    }

    /**
     * 包装异步任务，保证 traceId 在子线程中透传。
     */
    public static <T> Supplier<T> wrap(Supplier<T> supplier) {
        String traceId = currentOrCreate();
        return () -> {
            String previous = getTraceId();
            MDC.put(TRACE_ID_MDC_KEY, traceId);
            try {
                return supplier.get();
            } finally {
                if (previous == null) {
                    MDC.remove(TRACE_ID_MDC_KEY);
                } else {
                    MDC.put(TRACE_ID_MDC_KEY, previous);
                }
            }
        };
    }
}
