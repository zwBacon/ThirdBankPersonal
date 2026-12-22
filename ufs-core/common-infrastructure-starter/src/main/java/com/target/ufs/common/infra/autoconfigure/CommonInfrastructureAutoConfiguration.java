package com.target.ufs.common.infra.autoconfigure;

import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.target.ufs.common.core.context.UserContext;
import com.target.ufs.common.infra.cache.CacheConfig;
import com.target.ufs.common.infra.cache.CacheProperties;
import com.target.ufs.common.infra.cache.CacheService;
import com.target.ufs.common.infra.mybatis.MyMetaObjectHandler;
import com.target.ufs.common.infra.mybatis.MybatisPlusConfig;
import com.target.ufs.common.infra.mybatis.MybatisPlusProperties;
import com.target.ufs.common.infra.web.GlobalExceptionHandler;
import com.target.ufs.common.infra.web.JacksonConfig;
import com.target.ufs.common.infra.web.TraceIdFilter;
import com.target.ufs.common.infra.web.context.UserContextImpl;
import com.target.ufs.common.infra.web.context.UserContextProperties;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cache.CacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;
import org.springframework.web.servlet.DispatcherServlet;

/**
 * UFS 基础设施自动装配（S4，M5 三段 @ConditionalOnClass 保护）。
 *
 * <p><b>三段保护</b>：</p>
 * <ul>
 *   <li>Web（{@link DispatcherServlet}）：GlobalExceptionHandler / TraceIdFilter / JacksonConfig / UserContextImpl</li>
 *   <li>MyBatis（{@link MybatisPlusInterceptor}）：MybatisPlusConfig / MyMetaObjectHandler</li>
 *   <li>Cache（{@link CacheManager}）：CacheConfig / CacheService</li>
 * </ul>
 *
 * <p>所有 {@code @Bean} 均带 {@link ConditionalOnMissingBean}，业务服务可通过自建 Bean 覆盖。</p>
 *
 * @author ufs-core
 */
@AutoConfiguration
@EnableConfigurationProperties({
        UserContextProperties.class,
        MybatisPlusProperties.class,
        CacheProperties.class
})
public class CommonInfrastructureAutoConfiguration {

    // ==================== Web 段 ====================

    /**
     * Web 段装配（Servlet 环境才生效）。
     */
    @Configuration(proxyBeanMethods = false)
    @ConditionalOnClass(DispatcherServlet.class)
    static class WebConfiguration {

        @Bean
        @ConditionalOnMissingBean
        public GlobalExceptionHandler globalExceptionHandler() {
            return new GlobalExceptionHandler();
        }

        @Bean
        @ConditionalOnMissingBean
        public TraceIdFilter traceIdFilter() {
            return new TraceIdFilter();
        }

        @Bean
        @Primary
        @ConditionalOnMissingBean(ObjectMapper.class)
        public ObjectMapper objectMapper(Jackson2ObjectMapperBuilder builder) {
            return JacksonConfig.buildObjectMapper(builder);
        }

        @Bean
        @ConditionalOnMissingBean(UserContext.class)
        public UserContext userContextImpl(UserContextProperties props) {
            return new UserContextImpl(props);
        }
    }

    // ==================== MyBatis 段 ====================

    /**
     * MyBatis 段装配（MP 存在才生效）。
     */
    @Configuration(proxyBeanMethods = false)
    @ConditionalOnClass(MybatisPlusInterceptor.class)
    static class MybatisConfiguration {

        @Bean
        @ConditionalOnMissingBean
        public MybatisPlusInterceptor mybatisPlusInterceptor(MybatisPlusProperties props) {
            return MybatisPlusConfig.buildInterceptor(props);
        }

        @Bean
        @ConditionalOnMissingBean(MetaObjectHandler.class)
        public MetaObjectHandler metaObjectHandler(UserContext userContext, MybatisPlusProperties props) {
            return new MyMetaObjectHandler(userContext, props);
        }
    }

    // ==================== Cache 段 ====================

    /**
     * Cache 段装配（CacheManager 存在才生效）。
     */
    @Configuration(proxyBeanMethods = false)
    @ConditionalOnClass(CacheManager.class)
    static class CacheConfiguration {

        @Bean
        @ConditionalOnMissingBean
        public CacheService cacheService(CacheManager cacheManager) {
            return new CacheService(cacheManager);
        }

        /**
         * Redis 缓存管理器装配（Redis 存在才生效，覆盖“Caffeine-only 场景”）。
         */
        @Configuration(proxyBeanMethods = false)
        @ConditionalOnClass(RedisConnectionFactory.class)
        static class RedisCacheManagerConfiguration {

            @Bean
            @Primary
            @ConditionalOnMissingBean
            public CacheManager cacheManager(RedisConnectionFactory factory, CacheProperties props) {
                return CacheConfig.buildCacheManager(factory, props);
            }
        }
    }
}
