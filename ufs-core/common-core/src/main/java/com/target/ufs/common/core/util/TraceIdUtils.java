package com.target.ufs.common.core.util;

import com.target.ufs.common.core.constant.HeaderConstants;
import org.slf4j.MDC;

import java.util.UUID;

/**
 * TraceId 工具（B5 新建，从产品中心 {@code TraceIdFilter} 内联逻辑提炼）。
 *
 * <p>MDC key 为 {@link HeaderConstants#TRACE_ID_MDC_KEY}（{@code "traceId"}），
 * 供 {@code Result.currentTraceId()} / {@code GlobalExceptionHandler} / 审计统一读取。</p>
 *
 * @author ufs-core
 */
public final class TraceIdUtils {

    private TraceIdUtils() {
        throw new UnsupportedOperationException("工具类禁止实例化");
    }

    /**
     * 生成 32 位无横线 UUID。
     *
     * @return 新 traceId
     */
    public static String generate() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    /**
     * 读取当前线程 MDC 中的 traceId。
     *
     * @return traceId；未设置返回 null
     */
    public static String getTraceId() {
        return MDC.get(HeaderConstants.TRACE_ID_MDC_KEY);
    }

    /**
     * 设置 traceId 到 MDC；null / blank 时清除。
     *
     * @param traceId traceId
     */
    public static void setTraceId(String traceId) {
        if (traceId == null || traceId.isBlank()) {
            MDC.remove(HeaderConstants.TRACE_ID_MDC_KEY);
        } else {
            MDC.put(HeaderConstants.TRACE_ID_MDC_KEY, traceId);
        }
    }

    /**
     * 清除 MDC 中的 traceId（请求结束时调用，防线程池串号）。
     */
    public static void clear() {
        MDC.remove(HeaderConstants.TRACE_ID_MDC_KEY);
    }
}
