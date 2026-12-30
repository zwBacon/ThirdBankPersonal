package com.target.ydbank.product.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.target.ydbank.product.entity.PrdAttachType;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * 产品附件类型数据访问：基础 CRUD 由 {@link BaseMapper} 提供，另含同类型内编码唯一性统计
 * 与状态条件更新。
 * <p>
 * 自定义 SQL 均显式带 {@code del_flag = 0}，逻辑删除条件对注解 SQL 不自动生效。
 */
@Mapper
public interface PrdAttachTypeMapper extends BaseMapper<PrdAttachType> {

    /**
     * 统计同一产品类型下的附件编码数量，附件编码同类型内唯一。
     */
    @Select("""
            SELECT COUNT(1) FROM prd_attach_type
             WHERE prod_type_id = #{prodTypeId}
               AND attach_code = #{attachCode}
               AND del_flag = 0
            """)
    long countByAttachCode(@Param("prodTypeId") Long prodTypeId, @Param("attachCode") String attachCode);

    /**
     * 状态条件更新（R-034）：仅当当前状态等于旧值时更新，返回更新行数，0 即并发冲突。
     */
    @Update("""
            UPDATE prd_attach_type
               SET status = #{targetStatus},
                   update_by = COALESCE(#{operatorId}, update_by),
                   update_time = CURRENT_TIMESTAMP,
                   version = version + 1
             WHERE id = #{attachTypeId}
               AND status = #{expectedStatus}
               AND del_flag = 0
            """)
    int casUpdateStatus(@Param("attachTypeId") Long attachTypeId,
                        @Param("expectedStatus") String expectedStatus,
                        @Param("targetStatus") String targetStatus,
                        @Param("operatorId") Long operatorId);
}
