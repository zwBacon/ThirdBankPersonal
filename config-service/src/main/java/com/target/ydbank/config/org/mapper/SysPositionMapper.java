package com.target.ydbank.config.org.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.target.ydbank.config.org.entity.SysPosition;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * 岗位数据访问：基础 CRUD 由 {@link BaseMapper} 提供，另含唯一性校验、引用计数与状态条件更新。
 * <p>
 * 岗位角色的存在性校验与名称回显由角色域 {@code SysRoleMapper} 提供。
 */
@Mapper
public interface SysPositionMapper extends BaseMapper<SysPosition> {

    /**
     * 统计同编码岗位数，用于岗位编码全局唯一校验。
     *
     * @param excludeId 排除的岗位 ID，新增时传 0
     */
    @Select("""
            SELECT COUNT(1) FROM sys_position
             WHERE position_code = #{positionCode} AND del_flag = 0 AND id <> #{excludeId}
            """)
    long countByCode(@Param("positionCode") String positionCode, @Param("excludeId") Long excludeId);

    /**
     * 统计同部门下同名岗位数：唯一性由「部门 + 岗位名称」保证（R-003）。
     *
     * @param excludeId 排除的岗位 ID，新增时传 0
     */
    @Select("""
            SELECT COUNT(1) FROM sys_position
             WHERE dept_id = #{deptId} AND position_name = #{positionName} AND del_flag = 0 AND id <> #{excludeId}
            """)
    long countByDeptAndName(@Param("deptId") Long deptId, @Param("positionName") String positionName,
                            @Param("excludeId") Long excludeId);

    /** 统计引用该岗位的用户数（含停用），用于删除校验（R-004） */
    @Select("SELECT COUNT(1) FROM sys_user WHERE position_id = #{positionId} AND del_flag = 0")
    long countUsers(@Param("positionId") Long positionId);

    /** 部门调整所属机构后，同步其下岗位的所属机构 */
    @Update("""
            UPDATE sys_position
               SET org_id = #{orgId},
                   update_by = COALESCE(#{operatorId}, update_by),
                   update_time = CURRENT_TIMESTAMP,
                   version = version + 1
             WHERE dept_id = #{deptId}
               AND del_flag = 0
            """)
    int updateOrgIdByDeptId(@Param("deptId") Long deptId, @Param("orgId") Long orgId,
                            @Param("operatorId") Long operatorId);

    /**
     * 状态条件更新（R-034）：仅当当前状态等于旧值时更新，返回更新行数，0 即并发冲突。
     */
    @Update("""
            UPDATE sys_position
               SET status = #{targetStatus},
                   update_by = COALESCE(#{operatorId}, update_by),
                   update_time = CURRENT_TIMESTAMP,
                   version = version + 1
             WHERE id = #{positionId}
               AND status = #{expectedStatus}
               AND del_flag = 0
            """)
    int casUpdateStatus(@Param("positionId") Long positionId,
                        @Param("expectedStatus") String expectedStatus,
                        @Param("targetStatus") String targetStatus,
                        @Param("operatorId") Long operatorId);

    /**
     * 逻辑删除，同时留存操作人与操作时间审计（R-004、R-040）。
     */
    @Update("""
            UPDATE sys_position
               SET del_flag = 1,
                   update_by = COALESCE(#{operatorId}, update_by),
                   update_time = CURRENT_TIMESTAMP,
                   version = version + 1
             WHERE id = #{positionId}
               AND del_flag = 0
            """)
    int logicDeleteById(@Param("positionId") Long positionId, @Param("operatorId") Long operatorId);
}
