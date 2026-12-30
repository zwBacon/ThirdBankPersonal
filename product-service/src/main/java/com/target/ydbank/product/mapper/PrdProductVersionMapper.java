package com.target.ydbank.product.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.target.ydbank.product.entity.PrdProductVersion;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDate;
import java.util.List;

/**
 * 产品版本数据访问：版本号递增、变更状态条件更新与生效应用。
 * <p>
 * 依据《产品中心》11.10：已生效版本不可覆盖，变更状态流转使用条件更新（R-034）。
 */
@Mapper
public interface PrdProductVersionMapper extends BaseMapper<PrdProductVersion> {

    /**
     * 查询产品当前最大版本号，无版本返回 0。
     */
    @Select("""
            SELECT COALESCE(MAX(version_no), 0) FROM prd_product_version
             WHERE product_id = #{productId} AND del_flag = 0
            """)
    Integer selectMaxVersionNo(@Param("productId") Long productId);

    /**
     * 查询产品的全部版本，按版本号倒序。
     */
    @Select("""
            SELECT * FROM prd_product_version
             WHERE product_id = #{productId} AND del_flag = 0
             ORDER BY version_no DESC
            """)
    List<PrdProductVersion> selectByProduct(@Param("productId") Long productId);

    /**
     * 查询产品最近一条审批中的变更版本。
     */
    @Select("""
            SELECT * FROM prd_product_version
             WHERE product_id = #{productId}
               AND change_status = 'APPROVING'
               AND del_flag = 0
             ORDER BY version_no DESC
             LIMIT 1
            """)
    PrdProductVersion selectApproving(@Param("productId") Long productId);

    /**
     * 变更状态条件更新：同时回写审批实例与生效日期。
     */
    @Update("""
            UPDATE prd_product_version
               SET change_status = #{targetStatus},
                   instance_id = COALESCE(#{instanceId,jdbcType=BIGINT}, instance_id),
                   effective_date = COALESCE(#{effectiveDate,jdbcType=DATE}, effective_date),
                   update_by = COALESCE(#{operatorId}, update_by),
                   update_time = CURRENT_TIMESTAMP,
                   version = version + 1
             WHERE id = #{versionId}
               AND change_status = #{expectedStatus}
               AND del_flag = 0
            """)
    int casUpdateStatus(@Param("versionId") Long versionId,
                        @Param("expectedStatus") String expectedStatus,
                        @Param("targetStatus") String targetStatus,
                        @Param("instanceId") Long instanceId,
                        @Param("effectiveDate") LocalDate effectiveDate,
                        @Param("operatorId") Long operatorId);
}
