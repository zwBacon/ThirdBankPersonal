package com.target.ydbank.config.org.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.target.ydbank.config.org.entity.SysDept;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * 部门数据访问：基础 CRUD 由 {@link BaseMapper} 提供，另含唯一性校验、引用计数与状态条件更新。
 * <p>
 * 自定义 SQL 均显式带 {@code del_flag = 0}，逻辑删除条件对注解 SQL 不自动生效。
 */
@Mapper
public interface SysDeptMapper extends BaseMapper<SysDept> {

    /**
     * 统计同编码部门数，用于部门编码全局唯一校验。
     *
     * @param excludeId 排除的部门 ID，新增时传 0
     */
    @Select("SELECT COUNT(1) FROM sys_dept WHERE dept_code = #{deptCode} AND del_flag = 0 AND id <> #{excludeId}")
    long countByCode(@Param("deptCode") String deptCode, @Param("excludeId") Long excludeId);

    /**
     * 统计同机构下同名部门数：唯一性由「机构 + 部门名称」联合保证（R-002）。
     *
     * @param excludeId 排除的部门 ID，新增时传 0
     */
    @Select("""
            SELECT COUNT(1) FROM sys_dept
             WHERE org_id = #{orgId} AND dept_name = #{deptName} AND del_flag = 0 AND id <> #{excludeId}
            """)
    long countByOrgAndName(@Param("orgId") Long orgId, @Param("deptName") String deptName,
                           @Param("excludeId") Long excludeId);

    /** 统计引用该部门的岗位数（含停用），用于删除校验（R-004） */
    @Select("SELECT COUNT(1) FROM sys_position WHERE dept_id = #{deptId} AND del_flag = 0")
    long countPositions(@Param("deptId") Long deptId);

    /** 统计引用该部门的用户数（含停用），用于删除校验（R-004） */
    @Select("SELECT COUNT(1) FROM sys_user WHERE dept_id = #{deptId} AND del_flag = 0")
    long countUsers(@Param("deptId") Long deptId);

    /**
     * 状态条件更新（R-034）：仅当当前状态等于旧值时更新，返回更新行数，0 即并发冲突。
     */
    @Update("""
            UPDATE sys_dept
               SET status = #{targetStatus},
                   update_by = COALESCE(#{operatorId}, update_by),
                   update_time = CURRENT_TIMESTAMP,
                   version = version + 1
             WHERE id = #{deptId}
               AND status = #{expectedStatus}
               AND del_flag = 0
            """)
    int casUpdateStatus(@Param("deptId") Long deptId,
                        @Param("expectedStatus") String expectedStatus,
                        @Param("targetStatus") String targetStatus,
                        @Param("operatorId") Long operatorId);

    /**
     * 逻辑删除，同时留存操作人与操作时间审计（R-004、R-040）。
     */
    @Update("""
            UPDATE sys_dept
               SET del_flag = 1,
                   update_by = COALESCE(#{operatorId}, update_by),
                   update_time = CURRENT_TIMESTAMP,
                   version = version + 1
             WHERE id = #{deptId}
               AND del_flag = 0
            """)
    int logicDeleteById(@Param("deptId") Long deptId, @Param("operatorId") Long operatorId);
}
