package com.target.ydbank.product.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.target.ydbank.product.entity.PrdCatalog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * 产品目录数据访问：编码唯一统计、下级目录计数与状态条件更新。
 * <p>
 * 自定义 SQL 均显式带 {@code del_flag = 0}，逻辑删除条件对注解 SQL 不自动生效。
 */
@Mapper
public interface PrdCatalogMapper extends BaseMapper<PrdCatalog> {

    /**
     * 统计目录编码占用数，用于新增与改码的唯一性校验。
     */
    @Select("SELECT COUNT(1) FROM prd_catalog WHERE catalog_code = #{catalogCode} AND del_flag = 0")
    long countByCatalogCode(@Param("catalogCode") String catalogCode);

    /**
     * 统计除指定目录外的编码占用数。
     */
    @Select("SELECT COUNT(1) FROM prd_catalog WHERE catalog_code = #{catalogCode} AND id <> #{excludeId} "
            + "AND del_flag = 0")
    long countByCatalogCodeExcluding(@Param("catalogCode") String catalogCode,
                                     @Param("excludeId") Long excludeId);

    /**
     * 统计下级目录数量。
     */
    @Select("SELECT COUNT(1) FROM prd_catalog WHERE parent_id = #{catalogId} AND del_flag = 0")
    long countChildren(@Param("catalogId") Long catalogId);

    /**
     * 状态条件更新：仅当当前状态等于旧值时更新，返回 0 即并发冲突（R-034）。
     */
    @Update("""
            UPDATE prd_catalog
               SET status = #{targetStatus},
                   update_by = COALESCE(#{operatorId}, update_by),
                   update_time = CURRENT_TIMESTAMP,
                   version = version + 1
             WHERE id = #{catalogId}
               AND status = #{expectedStatus}
               AND del_flag = 0
            """)
    int casUpdateStatus(@Param("catalogId") Long catalogId,
                        @Param("expectedStatus") String expectedStatus,
                        @Param("targetStatus") String targetStatus,
                        @Param("operatorId") Long operatorId);
}
