package com.target.ydbank.gateway.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.OptimisticLockerInnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import com.target.ydbank.gateway.support.UserContextHolder;
import org.apache.ibatis.reflection.MetaObject;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.LocalDateTime;

/**
 * 持久层配置：Mapper 扫描、乐观锁插件与审计字段自动填充。
 * <p>
 * 依据《全局规约》6.3、6.5：必备字段齐全，并发修改使用 version 乐观锁。
 */
@Configuration
@MapperScan("com.target.ydbank.gateway.mapper")
public class MybatisPlusConfig {

    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        interceptor.addInnerInterceptor(new OptimisticLockerInnerInterceptor());
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor(DbType.POSTGRE_SQL));
        return interceptor;
    }

    @Bean
    public MetaObjectHandler auditFieldMetaObjectHandler() {
        return new AuditFieldMetaObjectHandler();
    }

    /**
     * 审计字段填充：create_time / update_time / version / del_flag 与操作人。
     * <p>
     * 直接赋值而不依赖 {@code strictFill}，确保 version、del_flag 在插入时即有值，
     * 且更新时 update_time 一定是本次操作时间。
     */
    static class AuditFieldMetaObjectHandler implements MetaObjectHandler {

        @Override
        public void insertFill(MetaObject metaObject) {
            LocalDateTime now = LocalDateTime.now();
            fillIfNull(metaObject, "createTime", now);
            fillIfNull(metaObject, "updateTime", now);
            fillIfNull(metaObject, "version", 0);
            fillIfNull(metaObject, "delFlag", 0);
            Long operatorId = UserContextHolder.get();
            if (operatorId != null) {
                fillIfNull(metaObject, "createBy", operatorId);
                fillIfNull(metaObject, "updateBy", operatorId);
            }
        }

        @Override
        public void updateFill(MetaObject metaObject) {
            setFieldValByName("updateTime", LocalDateTime.now(), metaObject);
            Long operatorId = UserContextHolder.get();
            if (operatorId != null) {
                setFieldValByName("updateBy", operatorId, metaObject);
            }
        }

        private static void fillIfNull(MetaObject metaObject, String fieldName, Object value) {
            if (metaObject.hasSetter(fieldName) && metaObject.getValue(fieldName) == null) {
                metaObject.setValue(fieldName, value);
            }
        }
    }
}
