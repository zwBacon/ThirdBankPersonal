package com.target.ufs.product.featureconfig;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * 字段白名单过滤器（v2.0.0 新增，PRODUCT_BACKEND v2.0.1 §3.11）。
 *
 * <p>契约（P0-1 裁决）：白名单外的字段<b>静默丢弃</b>；开发环境 log.warn；生产环境抽样记录。</p>
 * <p>用于 PUT /products/{id}（#7）/ POST /products（#6）/ PUT /feature-sets（#18）。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FieldWhitelistFilter {

    private final ObjectMapper objectMapper;

    /**
     * 将 request 对象转为 Map 并过滤掉白名单外的 key。
     *
     * @param request   请求对象（DTO）
     * @param whitelist 白名单 key 集合
     * @return 仅包含白名单 key 的 Map
     */
    public Map<String, Object> apply(Object request, Set<String> whitelist) {
        if (request == null) return new HashMap<>();
        if (whitelist == null || whitelist.isEmpty()) return new HashMap<>();

        Map<String, Object> map = objectMapper.convertValue(request,
                new TypeReference<Map<String, Object>>() {});

        Map<String, Object> filtered = new HashMap<>();
        for (Map.Entry<String, Object> e : map.entrySet()) {
            if (whitelist.contains(e.getKey())) {
                filtered.put(e.getKey(), e.getValue());
            } else if (log.isDebugEnabled()) {
                log.warn("丢弃白名单外字段: key={}", e.getKey());
            }
        }
        return filtered;
    }
}
