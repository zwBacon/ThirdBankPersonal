package com.target.ydbank.config.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.OptimisticLockerInnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import com.target.ydbank.config.support.UserContextHolder;
import com.target.ydbank.iam.core.DataScopeInterceptor;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.reflection.MetaObject;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.LocalDateTime;

/**
 * 持久层配置：Mapper 扫描、乐观锁插件、分页插件与审计字段自动填充。
 * <p>
 * 依据《全局规约》6.3、6.5：必备字段齐全，并发修改使用 version 乐观锁。
 */
@Configuration
@MapperScan(basePackages = "com.target.ydbank.config", annotationClass = Mapper.class)
public class MybatisPlusConfig {

    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        // 模块数据隔离：对 plt_ 表自动追加 module_code 条件，超管跨模块查看走显式旁路
        interceptor.addInnerInterceptor(new DataScopeInterceptor());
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
