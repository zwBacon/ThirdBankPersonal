package com.target.ydbank.product.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.target.ydbank.product.entity.PrdProductShelfPlan;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 定时上下架计划数据访问：到期计划扫描与状态条件更新（R-034）。
 */
@Mapper
public interface PrdProductShelfPlanMapper extends BaseMapper<PrdProductShelfPlan> {

    /**
     * 扫描已到执行时间的待执行计划，按计划时间升序。
     */
    @Select("""
            SELECT * FROM prd_product_shelf_plan
             WHERE status = 'PENDING'
               AND plan_time <= #{now,jdbcType=TIMESTAMP}
               AND del_flag = 0
             ORDER BY plan_time, id
             LIMIT 100
            """)
    List<PrdProductShelfPlan> selectDue(@Param("now") LocalDateTime now);

    /**
     * 查询产品的待执行计划，按计划时间升序。
     */
    @Select("""
            SELECT * FROM prd_product_shelf_plan
             WHERE product_id = #{productId}
               AND status = 'PENDING'
               AND del_flag = 0
             ORDER BY plan_time, id
            """)
    List<PrdProductShelfPlan> selectPendingByProduct(@Param("productId") Long productId);

    /**
     * 计划状态条件更新，执行或取消时回写执行时间与失败原因。
     */
    @Update("""
            UPDATE prd_product_shelf_plan
               SET status = #{targetStatus},
                   executed_time = COALESCE(#{executedTime,jdbcType=TIMESTAMP}, executed_time),
                   fail_reason = #{failReason,jdbcType=VARCHAR},
                   update_by = COALESCE(#{operatorId}, update_by),
                   update_time = CURRENT_TIMESTAMP,
                   version = version + 1
             WHERE id = #{planId}
               AND status = #{expectedStatus}
               AND del_flag = 0
            """)
    int casUpdateStatus(@Param("planId") Long planId,
                        @Param("expectedStatus") String expectedStatus,
                        @Param("targetStatus") String targetStatus,
                        @Param("executedTime") LocalDateTime executedTime,
                        @Param("failReason") String failReason,
                        @Param("operatorId") Long operatorId);
}
