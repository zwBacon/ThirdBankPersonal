package com.target.ydbank.config.approval.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.target.ydbank.config.approval.dto.TimeoutStatItemVO;
import com.target.ydbank.config.approval.entity.PltApprovalTask;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 审批任务数据访问：任务状态流转、转办、超时扫描与角标统计。
 */
@Mapper
public interface PltApprovalTaskMapper extends BaseMapper<PltApprovalTask> {

    /**
     * 任务状态条件更新：仅当状态等于旧值时更新，返回 0 即已被他人处理（R-034）。
     */
    @Update("""
            UPDATE plt_approval_task
               SET status = #{targetStatus},
                   opinion = COALESCE(#{opinion}, opinion),
                   end_time = COALESCE(#{endTime}, end_time),
                   stay_minutes = COALESCE(#{stayMinutes}, stay_minutes),
                   update_by = COALESCE(#{operatorId}, update_by),
                   update_time = CURRENT_TIMESTAMP,
                   version = version + 1
             WHERE id = #{taskId}
               AND status = #{expectedStatus}
               AND del_flag = 0
            """)
    int casFinish(@Param("taskId") Long taskId,
                  @Param("expectedStatus") String expectedStatus,
                  @Param("targetStatus") String targetStatus,
                  @Param("opinion") String opinion,
                  @Param("endTime") LocalDateTime endTime,
                  @Param("stayMinutes") Integer stayMinutes,
                  @Param("operatorId") Long operatorId);

    /**
     * 转办：任务保持待审批，审批人改为目标用户，条件更新防止并发重复转办。
     */
    @Update("""
            UPDATE plt_approval_task
               SET approver_id = #{targetApproverId},
                   approver_name = #{targetApproverName},
                   transfer_from_id = #{expectedApproverId},
                   transfer_to_id = #{targetApproverId},
                   update_by = COALESCE(#{operatorId}, update_by),
                   update_time = CURRENT_TIMESTAMP,
                   version = version + 1
             WHERE id = #{taskId}
               AND status = 'PENDING'
               AND approver_id = #{expectedApproverId}
               AND del_flag = 0
            """)
    int transfer(@Param("taskId") Long taskId,
                 @Param("expectedApproverId") Long expectedApproverId,
                 @Param("targetApproverId") Long targetApproverId,
                 @Param("targetApproverName") String targetApproverName,
                 @Param("operatorId") Long operatorId);

    /**
     * 查询实例下待审批任务，按节点顺序升序。
     */
    @Select("SELECT * FROM plt_approval_task WHERE instance_id = #{instanceId} AND status = 'PENDING' "
            + "AND del_flag = 0 ORDER BY node_seq ASC, id ASC")
    List<PltApprovalTask> selectPendingByInstance(@Param("instanceId") Long instanceId);

    /**
     * 查询全部待审批任务，按节点顺序升序。
     */
    @Select("SELECT * FROM plt_approval_task WHERE instance_id = #{instanceId} AND del_flag = 0 "
            + "ORDER BY node_seq ASC, id ASC")
    List<PltApprovalTask> selectByInstance(@Param("instanceId") Long instanceId);

    /**
     * 扫描超时任务：每日 08:00 由定时任务调用。
     */
    @Select("SELECT * FROM plt_approval_task WHERE status = 'PENDING' AND deadline IS NOT NULL "
            + "AND deadline < #{now} AND del_flag = 0 ORDER BY deadline ASC")
    List<PltApprovalTask> selectOverdue(@Param("now") LocalDateTime now);

    /**
     * 角标统计：当前用户名下待审批任务数。
     */
    @Select("SELECT COUNT(1) FROM plt_approval_task WHERE approver_id = #{approverId} AND status = 'PENDING' "
            + "AND del_flag = 0")
    long countPendingByApprover(@Param("approverId") Long approverId);

    /**
     * 实例级联清理：实例退回或终止时，其余待审批任务统一置为已退回。
     */
    @Update("""
            UPDATE plt_approval_task
               SET status = 'RETURNED',
                   end_time = CURRENT_TIMESTAMP,
                   update_by = COALESCE(#{operatorId}, update_by),
                   update_time = CURRENT_TIMESTAMP,
                   version = version + 1
             WHERE instance_id = #{instanceId}
               AND status = 'PENDING'
               AND del_flag = 0
            """)
    int returnPendingByInstance(@Param("instanceId") Long instanceId, @Param("operatorId") Long operatorId);

    /**
     * 超时统计按审批人明细，口径为审批超时退回的任务数。
     */
    @Select("SELECT approver_id AS approverId, MAX(approver_name) AS approverName, COUNT(1) AS total "
            + "FROM plt_approval_task WHERE status = 'TIMEOUT_RETURNED' AND del_flag = 0 "
            + "GROUP BY approver_id ORDER BY total DESC")
    List<TimeoutStatItemVO> timeoutStatsByApprover();
}
