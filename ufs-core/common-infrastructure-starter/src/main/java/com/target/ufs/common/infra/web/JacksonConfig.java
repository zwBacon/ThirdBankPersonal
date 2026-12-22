package com.target.ufs.common.infra.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateDeserializer;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateSerializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import com.target.ufs.common.core.constant.DateTimeConstants;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Jackson 全局配置工厂（S4 starter 统一实现）。
 *
 * <p><b>规则</b>：</p>
 * <ul>
 *   <li>{@link Long} / {@code long} → 字符串（前端 JS 精度保护）</li>
 *   <li>{@link LocalDateTime} → {@link DateTimeConstants#DATETIME}（19 位）</li>
 *   <li>{@link LocalDate} → {@link DateTimeConstants#DATE}（{@code yyyy-MM-dd}）</li>
 *   <li>禁用 {@link SerializationFeature#WRITE_DATES_AS_TIMESTAMPS}</li>
 * </ul>
 *
 * <p><b>产品中心 23 位保留说明</b>：产品中心当前 DB 存 23 位（D3）。S5 迁移时，
 * 产品中心可通过自建 {@code ObjectMapper} Bean 覆盖（AutoConfiguration 里
 * {@code @ConditionalOnMissingBean(ObjectMapper.class)} 已保护），
 * 或改写为统一 19 位属 P2 待办（PRODUCT_BACKEND 16 章）。</p>
 *
 * @author ufs-core
 */
public final class JacksonConfig {

    private JacksonConfig() {
        throw new UnsupportedOperationException("配置工厂类禁止实例化");
    }

    /**
     * 构建标准 {@link ObjectMapper}。
     *
     * @param builder Spring Boot 提供的 builder（含系统级配置）
     * @return 装配好的 ObjectMapper
     */
    public static ObjectMapper buildObjectMapper(Jackson2ObjectMapperBuilder builder) {
        ObjectMapper om = builder.createXmlMapper(false).build();

        DateTimeFormatter dt = DateTimeFormatter.ofPattern(DateTimeConstants.DATETIME);
        DateTimeFormatter d = DateTimeFormatter.ofPattern(DateTimeConstants.DATE);
        JavaTimeModule time = new JavaTimeModule();
        time.addSerializer(LocalDateTime.class, new LocalDateTimeSerializer(dt));
        time.addDeserializer(LocalDateTime.class, new LocalDateTimeDeserializer(dt));
        time.addSerializer(LocalDate.class, new LocalDateSerializer(d));
        time.addDeserializer(LocalDate.class, new LocalDateDeserializer(d));
        om.registerModule(time);

        SimpleModule simple = new SimpleModule();
        simple.addSerializer(Long.class, ToStringSerializer.instance);
        simple.addSerializer(Long.TYPE, ToStringSerializer.instance);
        om.registerModule(simple);

        om.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        return om;
    }
}
