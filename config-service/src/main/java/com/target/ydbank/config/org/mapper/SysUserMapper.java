package com.target.ydbank.config.org.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.target.ydbank.config.org.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * 用户数据访问：基础 CRUD 由 {@link BaseMapper} 提供，另含唯一性校验、密码与首登标志更新、
 * 状态条件更新与在途审批任务统计。
 */
@Mapper
public interface SysUserMapper extends BaseMapper<SysUser> {

    /**
     * 统计同用户名用户数，用户名全局唯一。
     *
     * @param excludeId 排除的用户 ID，新增时传 0
     */
    @Select("SELECT COUNT(1) FROM sys_user WHERE username = #{username} AND del_flag = 0 AND id <> #{excludeId}")
    long countByUsername(@Param("username") String username, @Param("excludeId") Long excludeId);

    /**
     * 更新密码哈希与首登标志：管理员只能重置为初始口令并置首登标志（R-007）。
     */
    @Update("""
            UPDATE sys_user
               SET password = #{passwordHash},
                   first_login_flag = #{firstLoginFlag},
                   password_update_time = CURRENT_TIMESTAMP,
                   update_by = COALESCE(#{operatorId}, update_by),
                   update_time = CURRENT_TIMESTAMP,
                   version = version + 1
             WHERE id = #{userId}
               AND del_flag = 0
            """)
    int updatePassword(@Param("userId") Long userId, @Param("passwordHash") String passwordHash,
                       @Param("firstLoginFlag") Integer firstLoginFlag, @Param("operatorId") Long operatorId);

    /** 清除首登标志，用户完成首登改密后调用 */
    @Update("""
            UPDATE sys_user
               SET first_login_flag = 0,
                   update_by = COALESCE(#{operatorId}, update_by),
                   update_time = CURRENT_TIMESTAMP,
                   version = version + 1
             WHERE id = #{userId}
               AND del_flag = 0
            """)
    int clearFirstLoginFlag(@Param("userId") Long userId, @Param("operatorId") Long operatorId);

    /**
     * 仅更新密码哈希（首登改密、自助改密），不改动首登标志。
     */
    @Update("""
            UPDATE sys_user
               SET password = #{passwordHash},
                   password_update_time = CURRENT_TIMESTAMP,
                   update_by = COALESCE(#{operatorId}, update_by),
                   update_time = CURRENT_TIMESTAMP,
                   version = version + 1
             WHERE id = #{userId}
               AND del_flag = 0
            """)
    int updatePasswordHash(@Param("userId") Long userId, @Param("passwordHash") String passwordHash,
                           @Param("operatorId") Long operatorId);

    /**
     * 状态条件更新（R-034）：仅当当前状态等于旧值时更新，返回更新行数，0 即并发冲突。
     */
    @Update("""
            UPDATE sys_user
               SET status = #{targetStatus},
                   update_by = COALESCE(#{operatorId}, update_by),
                   update_time = CURRENT_TIMESTAMP,
                   version = version + 1
             WHERE id = #{userId}
               AND status = #{expectedStatus}
               AND del_flag = 0
            """)
    int casUpdateStatus(@Param("userId") Long userId,
                        @Param("expectedStatus") String expectedStatus,
                        @Param("targetStatus") String targetStatus,
                        @Param("operatorId") Long operatorId);

    /**
     * 统计用户名下在途审批任务数：停用前须完成离岗交接（R-008）。
     * <p>
     * 审批任务状态 PENDING 视为在途；平台能力数据按 module_code 隔离，此处为跨模块统计。
     */
    @Select("SELECT COUNT(1) FROM plt_approval_task WHERE approver_id = #{userId} AND status = 'PENDING' "
            + "AND del_flag = 0")
    long countPendingApprovalTasks(@Param("userId") Long userId);

    /**
     * 按机构 + 部门 + 岗位取当前在岗审批人：审批节点「按岗位解析」使用，人员变动自动适配。
     */
    @Select("SELECT * FROM sys_user WHERE org_id = #{orgId} AND dept_id = #{deptId} "
            + "AND position_id = #{positionId} AND status = 'ENABLED' AND approval_enabled = 1 "
            + "AND del_flag = 0 ORDER BY id LIMIT 1")
    SysUser selectApproverByPosition(@Param("orgId") Long orgId, @Param("deptId") Long deptId,
                                     @Param("positionId") Long positionId);
}
