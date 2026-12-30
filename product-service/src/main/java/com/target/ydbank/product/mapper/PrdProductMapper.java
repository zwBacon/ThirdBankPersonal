package com.target.ydbank.product.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.target.ydbank.product.dto.NameCountVO;
import com.target.ydbank.product.entity.PrdProduct;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 产品主表数据访问：基础 CRUD 由 {@link BaseMapper} 提供，另含产品代码全局唯一统计与状态条件更新。
 * <p>
 * 依据 R-023：产品代码删除不释放，代码唯一性统计不追加 {@code del_flag} 条件；
 * 状态流转使用条件更新，返回 0 即并发冲突（R-034）。
 */
@Mapper
public interface PrdProductMapper extends BaseMapper<PrdProduct> {

    /**
     * 统计产品代码占用数，含逻辑删除记录：删除不释放产品代码（R-023）。
     */
    @Select("SELECT COUNT(1) FROM prd_product WHERE prod_code = #{prodCode}")
    long countByProdCode(@Param("prodCode") String prodCode);

    /**
     * 统计除指定产品外的产品代码占用数，用于草稿态改码时的唯一性校验（R-023）。
     */
    @Select("SELECT COUNT(1) FROM prd_product WHERE prod_code = #{prodCode} AND id <> #{excludeId}")
    long countByProdCodeExcluding(@Param("prodCode") String prodCode, @Param("excludeId") Long excludeId);

    /**
     * 状态条件更新：仅当当前状态等于旧值时更新；申报提交时同时落申报提交时间。
     */
    @Update("""
            UPDATE prd_product
               SET prod_status = #{targetStatus},
                   declare_submit_time = COALESCE(#{declareSubmitTime,jdbcType=TIMESTAMP}, declare_submit_time),
                   update_by = COALESCE(#{operatorId}, update_by),
                   update_time = CURRENT_TIMESTAMP,
                   version = version + 1
             WHERE id = #{productId}
               AND prod_status = #{expectedStatus}
               AND del_flag = 0
            """)
    int casUpdateStatus(@Param("productId") Long productId,
                        @Param("expectedStatus") String expectedStatus,
                        @Param("targetStatus") String targetStatus,
                        @Param("declareSubmitTime") LocalDateTime declareSubmitTime,
                        @Param("operatorId") Long operatorId);

    /**
     * 发行信息完整标志置位：仅当尚未置位时更新，实现「完整后基础信息锁定」不可逆（R-027）。
     */
    @Update("""
            UPDATE prd_product
               SET issue_complete_flag = 1,
                   update_by = COALESCE(#{operatorId}, update_by),
                   update_time = CURRENT_TIMESTAMP,
                   version = version + 1
             WHERE id = #{productId}
               AND issue_complete_flag = 0
               AND del_flag = 0
            """)
    int casMarkIssueComplete(@Param("productId") Long productId, @Param("operatorId") Long operatorId);

    /**
     * 上下架条件更新：产品状态与上下架状态同时作为条件，避免并发重复上架或下架（R-034）。
     * <p>
     * 上下架状态以 {@code COALESCE(..., 'OFF_SHELF')} 归一，兼容尚未上架产品的空值。
     */
    @Update("""
            UPDATE prd_product
               SET prod_status = #{targetProdStatus},
                   shelf_status = #{targetShelfStatus},
                   update_by = COALESCE(#{operatorId}, update_by),
                   update_time = CURRENT_TIMESTAMP,
                   version = version + 1
             WHERE id = #{productId}
               AND prod_status = #{expectedProdStatus}
               AND del_flag = 0
               AND COALESCE(shelf_status, 'OFF_SHELF') = COALESCE(#{expectedShelfStatus}, 'OFF_SHELF')
            """)
    int casUpdateShelf(@Param("productId") Long productId,
                       @Param("expectedProdStatus") String expectedProdStatus,
                       @Param("targetProdStatus") String targetProdStatus,
                       @Param("expectedShelfStatus") String expectedShelfStatus,
                       @Param("targetShelfStatus") String targetShelfStatus,
                       @Param("operatorId") Long operatorId);

    /**
     * 按产品状态分组统计，用于产品看板状态分布；归属用户为空表示全量（超级管理员）。
     */
    @Select("""
            <script>
            SELECT prod_status AS name, COUNT(1) AS total
              FROM prd_product
             WHERE del_flag = 0
            <if test="ownerUserId != null"> AND owner_user_id = #{ownerUserId}</if>
             GROUP BY prod_status
            </script>
            """)
    List<NameCountVO> countGroupByStatus(@Param("ownerUserId") Long ownerUserId);

    /**
     * 按产品类型编码分组统计，用于产品看板类型分布；归属用户为空表示全量（超级管理员）。
     */
    @Select("""
            <script>
            SELECT COALESCE(prod_type_code, 'UNKNOWN') AS name, COUNT(1) AS total
              FROM prd_product
             WHERE del_flag = 0
            <if test="ownerUserId != null"> AND owner_user_id = #{ownerUserId}</if>
             GROUP BY prod_type_code
            </script>
            """)
    List<NameCountVO> countGroupByTypeCode(@Param("ownerUserId") Long ownerUserId);
}
