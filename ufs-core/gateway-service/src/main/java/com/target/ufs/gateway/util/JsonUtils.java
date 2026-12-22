package com.target.ufs.gateway.util;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateDeserializer;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateSerializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import com.target.ufs.gateway.enums.GatewayErrorCodeEnum;
import com.target.ufs.gateway.exception.GatewayException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * JSON 序列化工具。
 *
 * <p>职责：为过滤器写错误响应等场景提供与产品中心一致的 JSON 序列化能力，
 * 不依赖 Spring 容器注入（避免过滤器写响应时出现 Bean 依赖顺序问题）。</p>
 *
 * <p>格式对齐（与产品中心一致）：</p>
 * <ul>
 *     <li>LocalDateTime：{@code yyyy-MM-dd HH:mm:ss:SSS}</li>
 *     <li>LocalDate：{@code yyyyMMdd}</li>
 *     <li>Long → String（防 JS 精度丢失，对齐 FRONTEND_SPEC 0.2 主键为 string）</li>
 * </ul>
 *
 * <p>说明：{@code JacksonConfig} 负责全局 ObjectMapper 配置，
 * 本类保持相同的格式规则，二者不得出现格式差异。</p>
 *
 * @author ufs-core
 * @version 1.0.0
 */
public final class JsonUtils {

    /** 时间格式：yyyy-MM-dd HH:mm:ss:SSS（23 位冒号，与产品中心一致） */
    public static final String DATE_TIME_PATTERN = "yyyy-MM-dd HH:mm:ss:SSS";

    /** 日期格式：yyyyMMdd（与产品中心一致） */
    public static final String DATE_PATTERN = "yyyyMMdd";

    private static final DateTimeFormatter DATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern(DATE_TIME_PATTERN);

    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern(DATE_PATTERN);

    private static final ObjectMapper OBJECT_MAPPER = buildObjectMapper();

    private JsonUtils() {
        throw new UnsupportedOperationException("工具类禁止实例化");
    }

    /**
     * 对象转 JSON 字符串。
     *
     * @param obj 对象
     * @return JSON 字符串
     * @throws GatewayException 序列化失败时抛出（错误码 SYSTEM_ERROR）
     */
    public static String toJson(Object obj) {
        if (obj == null) {
            return null;
        }
        try {
            return OBJECT_MAPPER.writeValueAsString(obj);
        } catch (JsonProcessingException e) {
            throw new GatewayException(GatewayErrorCodeEnum.SYSTEM_ERROR, "JSON 序列化失败", e);
        }
    }

    /**
     * JSON 字符串转对象。
     *
     * @param json  JSON 字符串
     * @param clazz 目标类型
     * @param <T>   类型
     * @return 目标对象
     * @throws GatewayException 反序列化失败时抛出（错误码 SYSTEM_ERROR）
     */
    public static <T> T parse(String json, Class<T> clazz) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            return OBJECT_MAPPER.readValue(json, clazz);
        } catch (JsonProcessingException e) {
            throw new GatewayException(GatewayErrorCodeEnum.SYSTEM_ERROR, "JSON 反序列化失败", e);
        }
    }

    /**
     * JSON 字符串转泛型对象（如 List / Map 嵌套类型）。
     *
     * @param json          JSON 字符串
     * @param typeReference Jackson 类型引用
     * @param <T>           类型
     * @return 目标对象
     * @throws GatewayException 反序列化失败时抛出（错误码 SYSTEM_ERROR）
     */
    public static <T> T parse(String json, TypeReference<T> typeReference) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            return OBJECT_MAPPER.readValue(json, typeReference);
        } catch (JsonProcessingException e) {
            throw new GatewayException(GatewayErrorCodeEnum.SYSTEM_ERROR, "JSON 反序列化失败", e);
        }
    }

    /**
     * 构建与产品中心格式一致的 ObjectMapper。
     *
     * @return ObjectMapper 实例
     */
    private static ObjectMapper buildObjectMapper() {
        ObjectMapper mapper = new ObjectMapper();

        JavaTimeModule javaTimeModule = new JavaTimeModule();
        javaTimeModule.addSerializer(LocalDateTime.class, new LocalDateTimeSerializer(DATE_TIME_FORMATTER));
        javaTimeModule.addSerializer(LocalDate.class, new LocalDateSerializer(DATE_FORMATTER));
        javaTimeModule.addDeserializer(LocalDateTime.class, new LocalDateTimeDeserializer(DATE_TIME_FORMATTER));
        javaTimeModule.addDeserializer(LocalDate.class, new LocalDateDeserializer(DATE_FORMATTER));

        SimpleModule longModule = new SimpleModule();
        longModule.addSerializer(Long.class, ToStringSerializer.instance);
        longModule.addSerializer(Long.TYPE, ToStringSerializer.instance);

        mapper.registerModule(javaTimeModule);
        mapper.registerModule(longModule);
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        mapper.disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
        return mapper;
    }
}
