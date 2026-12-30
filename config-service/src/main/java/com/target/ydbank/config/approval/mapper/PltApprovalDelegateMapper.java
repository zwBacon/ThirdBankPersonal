package com.target.ydbank.config.approval.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.target.ydbank.config.approval.entity.PltApprovalDelegate;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDate;

/**
 * 审批委托数据访问：委托期内被委托人可处理委托人任务，委托链不得成环。
 */
@Mapper
public interface PltApprovalDelegateMapper extends BaseMapper<PltApprovalDelegate> {

    /**
     * 判定委托是否在有效期内：被委托人据此获得代为处理权。
     *
     * @param bizType 业务类型，委托 biz_type 为空表示全部业务类型
     */
    @Select("SELECT COUNT(1) FROM plt_approval_delegate WHERE delegator_id = #{delegatorId} "
            + "AND delegatee_id = #{delegateeId} AND status = 'ENABLED' AND del_flag = 0 "
            + "AND #{today} BETWEEN start_date AND end_date "
            + "AND (biz_type IS NULL OR biz_type = #{bizType})")
    long countEffective(@Param("delegatorId") Long delegatorId,
                        @Param("delegateeId") Long delegateeId,
                        @Param("bizType") String bizType,
                        @Param("today") LocalDate today);

    /**
     * 状态条件更新：停用与撤销使用（R-034）。
     */
    @Update("""
            UPDATE plt_approval_delegate
               SET status = #{targetStatus},
                   update_by = COALESCE(#{operatorId}, update_by),
                   update_time = CURRENT_TIMESTAMP,
                   version = version + 1
             WHERE id = #{delegateId}
               AND status = #{expectedStatus}
               AND del_flag = 0
            """)
    int casUpdateStatus(@Param("delegateId") Long delegateId,
                        @Param("expectedStatus") String expectedStatus,
                        @Param("targetStatus") String targetStatus,
                        @Param("operatorId") Long operatorId);
}
