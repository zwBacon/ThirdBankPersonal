package com.target.ufs.common.infra.mybatis;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.OptimisticLockerInnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;

/**
 * MyBatis-Plus 插件工厂（S4 starter 统一实现）。
 *
 * <p><b>插件顺序</b>：乐观锁 → 分页（PG + maxLimit）。</p>
 *
 * @author ufs-core
 */
public final class MybatisPlusConfig {

    private MybatisPlusConfig() {
        throw new UnsupportedOperationException("配置工厂类禁止实例化");
    }

    /**
     * 构建 MP 拦截器。
     *
     * @param props 分页配置（maxLimit）
     * @return 装配好乐观锁 + 分页的拦截器
     */
    public static MybatisPlusInterceptor buildInterceptor(MybatisPlusProperties props) {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        interceptor.addInnerInterceptor(new OptimisticLockerInnerInterceptor());

        PaginationInnerInterceptor pagination = new PaginationInnerInterceptor(DbType.POSTGRE_SQL);
        pagination.setMaxLimit((long) props.getMaxPageSize());
        interceptor.addInnerInterceptor(pagination);
        return interceptor;
    }
}
