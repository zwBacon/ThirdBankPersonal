package com.target.ufs.product.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateDeserializer;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateSerializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import com.target.ufs.product.common.util.ProductDateRangeUtils;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Jackson 全局配置：
 * 1) 时间输出 yyyy-MM-dd HH:mm:ss:SSS（23 位冒号，符合前端 v2.0 约定）
 * 2) 日期输出 yyyyMMdd
 * 3) Long → String（避免 JS 精度丢失，ID 一律 String 化）
 */
@Configuration
public class JacksonConfig {

    @Bean
    @Primary
    public ObjectMapper objectMapper(Jackson2ObjectMapperBuilder builder) {
        ObjectMapper om = builder.createXmlMapper(false).build();

        JavaTimeModule time = new JavaTimeModule();
        time.addSerializer(LocalDateTime.class, new LocalDateTimeSerializer(ProductDateRangeUtils.DATETIME));
        time.addDeserializer(LocalDateTime.class, new LocalDateTimeDeserializer(ProductDateRangeUtils.DATETIME));
        time.addSerializer(LocalDate.class, new LocalDateSerializer(ProductDateRangeUtils.DATE));
        time.addDeserializer(LocalDate.class, new LocalDateDeserializer(ProductDateRangeUtils.DATE));
        om.registerModule(time);

        SimpleModule simple = new SimpleModule();
        simple.addSerializer(Long.class, ToStringSerializer.instance);
        simple.addSerializer(Long.TYPE, ToStringSerializer.instance);
        om.registerModule(simple);

        om.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        return om;
    }
}
