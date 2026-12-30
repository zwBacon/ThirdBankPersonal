package com.target.ydbank.product.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.target.ydbank.product.entity.PrdType;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * 产品类型数据访问：基础 CRUD 由 {@link BaseMapper} 提供，另含编码唯一性统计、
 * 状态条件更新与字段定义版本游标递增。
 * <p>
 * 自定义 SQL 均显式带 {@code del_flag = 0}，逻辑删除条件对注解 SQL 不自动生效。
 */
@Mapper
public interface PrdTypeMapper extends BaseMapper<PrdType> {

    /**
     * 按产品类型编码统计未删除记录数，含停用类型：编码全局唯一，停用后不可复用。
     */
    @Select("SELECT COUNT(1) FROM prd_type WHERE prod_type_code = #{prodTypeCode} AND del_flag = 0")
    long countByTypeCode(@Param("prodTypeCode") String prodTypeCode);

    /**
     * 状态条件更新（R-034）：仅当当前状态等于旧值时更新，返回更新行数，0 即并发冲突。
     */
    @Update("""
            UPDATE prd_type
               SET status = #{targetStatus},
                   update_by = COALESCE(#{operatorId}, update_by),
                   update_time = CURRENT_TIMESTAMP,
                   version = version + 1
             WHERE id = #{prodTypeId}
               AND status = #{expectedStatus}
               AND del_flag = 0
            """)
    int casUpdateStatus(@Param("prodTypeId") Long prodTypeId,
                        @Param("expectedStatus") String expectedStatus,
                        @Param("targetStatus") String targetStatus,
                        @Param("operatorId") Long operatorId);

    /**
     * 字段定义版本游标条件递增：仅当游标仍为期望版本时推进，返回 0 即存在并发修改。
     */
    @Update("""
            UPDATE prd_type
               SET field_version = #{newVersion},
                   update_by = COALESCE(#{operatorId}, update_by),
                   update_time = CURRENT_TIMESTAMP,
                   version = version + 1
             WHERE id = #{prodTypeId}
               AND field_version = #{expectedVersion}
               AND del_flag = 0
            """)
    int casUpdateFieldVersion(@Param("prodTypeId") Long prodTypeId,
                              @Param("expectedVersion") Integer expectedVersion,
                              @Param("newVersion") Integer newVersion,
                              @Param("operatorId") Long operatorId);
}
