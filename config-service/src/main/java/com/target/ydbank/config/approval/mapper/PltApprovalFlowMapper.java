package com.target.ydbank.config.approval.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.target.ydbank.config.approval.entity.PltApprovalFlow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * 审批流模板数据访问：启用唯一性校验（R-015）与状态条件更新（R-034）。
 */
@Mapper
public interface PltApprovalFlowMapper extends BaseMapper<PltApprovalFlow> {

    /**
     * 统计同业务类型下启用中的模板数，排除指定模板。
     *
     * @param bizType   业务类型
     * @param excludeId 排除的模板 ID，新增时传 0
     */
    @Select("SELECT COUNT(1) FROM plt_approval_flow WHERE biz_type = #{bizType} AND status = 'ENABLED' "
            + "AND del_flag = 0 AND id <> #{excludeId}")
    long countEnabledByBizType(@Param("bizType") String bizType, @Param("excludeId") Long excludeId);

    /**
     * 状态条件更新：仅当当前状态等于旧值时更新，返回 0 即并发冲突。
     */
    @Update("""
            UPDATE plt_approval_flow
               SET status = #{targetStatus},
                   update_by = COALESCE(#{operatorId}, update_by),
                   update_time = CURRENT_TIMESTAMP,
                   version = version + 1
             WHERE id = #{flowId}
               AND status = #{expectedStatus}
               AND del_flag = 0
            """)
    int casUpdateStatus(@Param("flowId") Long flowId,
                        @Param("expectedStatus") String expectedStatus,
                        @Param("targetStatus") String targetStatus,
                        @Param("operatorId") Long operatorId);
}
