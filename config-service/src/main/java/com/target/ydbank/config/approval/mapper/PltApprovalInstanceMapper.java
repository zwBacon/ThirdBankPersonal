package com.target.ydbank.config.approval.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.target.ydbank.config.approval.entity.PltApprovalInstance;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;

/**
 * 审批实例数据访问：状态流转与节点推进一律使用条件更新（R-034）。
 */
@Mapper
public interface PltApprovalInstanceMapper extends BaseMapper<PltApprovalInstance> {

    /**
     * 实例状态条件更新，结束时间仅在通过终态时写入。
     */
    @Update("""
            UPDATE plt_approval_instance
               SET status = #{targetStatus},
                   finish_time = COALESCE(#{finishTime}, finish_time),
                   update_by = COALESCE(#{operatorId}, update_by),
                   update_time = CURRENT_TIMESTAMP,
                   version = version + 1
             WHERE id = #{instanceId}
               AND status = #{expectedStatus}
               AND del_flag = 0
            """)
    int casUpdateStatus(@Param("instanceId") Long instanceId,
                        @Param("expectedStatus") String expectedStatus,
                        @Param("targetStatus") String targetStatus,
                        @Param("finishTime") LocalDateTime finishTime,
                        @Param("operatorId") Long operatorId);

    /**
     * 推进当前节点：实例状态条件更新，同时刷新当前节点与流程截止时间。
     */
    @Update("""
            UPDATE plt_approval_instance
               SET status = #{targetStatus},
                   current_node_id = #{nodeId},
                   current_node_name = #{nodeName},
                   deadline = #{deadline},
                   update_by = COALESCE(#{operatorId}, update_by),
                   update_time = CURRENT_TIMESTAMP,
                   version = version + 1
             WHERE id = #{instanceId}
               AND status = #{expectedStatus}
               AND del_flag = 0
            """)
    int advanceNode(@Param("instanceId") Long instanceId,
                    @Param("expectedStatus") String expectedStatus,
                    @Param("targetStatus") String targetStatus,
                    @Param("nodeId") Long nodeId,
                    @Param("nodeName") String nodeName,
                    @Param("deadline") LocalDateTime deadline,
                    @Param("operatorId") Long operatorId);

    /**
     * 累计超时次数递增。
     */
    @Update("""
            UPDATE plt_approval_instance
               SET timeout_count = timeout_count + 1,
                   update_by = COALESCE(#{operatorId}, update_by),
                   update_time = CURRENT_TIMESTAMP,
                   version = version + 1
             WHERE id = #{instanceId}
               AND del_flag = 0
            """)
    int incrementTimeoutCount(@Param("instanceId") Long instanceId, @Param("operatorId") Long operatorId);

    /**
     * 查询某一业务对象最近一条实例，用于连续超时重提升级紧急程度（R-019）。
     */
    @Select("SELECT * FROM plt_approval_instance WHERE biz_type = #{bizType} AND biz_id = #{bizId} "
            + "AND del_flag = 0 ORDER BY id DESC LIMIT 1")
    PltApprovalInstance selectLatestByBiz(@Param("bizType") String bizType, @Param("bizId") String bizId);
}
