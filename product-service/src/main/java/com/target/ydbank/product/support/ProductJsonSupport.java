package com.target.ydbank.product.support;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 产品要素 JSON 支撑：变更前后值快照的序列化与反序列化。
 * <p>
 * 依据《产品中心》11.10：变更版本须记录变更前后值，按字段编码保存键值对。
 */
public final class ProductJsonSupport {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private static final TypeReference<LinkedHashMap<String, String>> MAP_TYPE =
            new TypeReference<>() {
            };

    private ProductJsonSupport() {
    }

    /**
     * 要素映射转 JSON，空映射返回空串。
     */
    public static String write(Map<String, String> values) {
        if (values == null || values.isEmpty()) {
            return "";
        }
        try {
            return OBJECT_MAPPER.writeValueAsString(values);
        } catch (JsonProcessingException ex) {
            throw new BizException(ErrorCode.SYSTEM_ERROR, "产品要素序列化失败");
        }
    }

    /**
     * JSON 转要素映射，空串返回空映射。
     */
    public static Map<String, String> read(String json) {
        if (json == null || json.isBlank()) {
            return new LinkedHashMap<>();
        }
        try {
            return OBJECT_MAPPER.readValue(json, MAP_TYPE);
        } catch (JsonProcessingException ex) {
            throw new BizException(ErrorCode.SYSTEM_ERROR, "产品要素解析失败");
        }
    }
}
