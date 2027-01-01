package com.target.ydbank.config.org.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.target.ydbank.config.org.dto.SysRoleOptionVO;
import com.target.ydbank.config.org.entity.SysRole;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.Collection;
import java.util.List;

/**
 * 角色数据访问：基础 CRUD 由 {@link BaseMapper} 提供，另含唯一性校验、引用计数、授权校验与用户权限并集查询。
 * <p>
 * 菜单、权限资源与模块注册域尚未实现，角色授权所需的只读校验暂由本 Mapper 承担。
 */
@Mapper
public interface SysRoleMapper extends BaseMapper<SysRole> {

    /**
     * 统计同编码角色数，角色编码全局唯一。
     *
     * @param excludeId 排除的角色 ID，新增时传 0
     */
    @Select("SELECT COUNT(1) FROM sys_role WHERE role_code = #{roleCode} AND del_flag = 0 AND id <> #{excludeId}")
    long countByCode(@Param("roleCode") String roleCode, @Param("excludeId") Long excludeId);

    /** 统计绑定该角色的岗位数（含停用） */
    @Select("SELECT COUNT(1) FROM sys_position WHERE role_id = #{roleId} AND del_flag = 0")
    long countPositions(@Param("roleId") Long roleId);

    /** 统计以该角色为主角色的用户数（含停用） */
    @Select("SELECT COUNT(1) FROM sys_user WHERE role_id = #{roleId} AND del_flag = 0")
    long countUsers(@Param("roleId") Long roleId);

    /** 统计以该角色为附加角色的用户数（含停用） */
    @Select("SELECT COUNT(1) FROM sys_user_role WHERE role_id = #{roleId} AND del_flag = 0")
    long countUserRoleRefs(@Param("roleId") Long roleId);

    /** 校验角色存在，用于岗位绑定角色校验 */
    @Select("SELECT COUNT(1) FROM sys_role WHERE id = #{roleId} AND del_flag = 0")
    long countById(@Param("roleId") Long roleId);

    /** 批量查询角色下拉选项，用于岗位列表回显 */
    @Select("""
            <script>
            SELECT id, role_code, role_name
              FROM sys_role
             WHERE del_flag = 0
               AND id IN
            <foreach collection="roleIds" item="roleId" open="(" separator="," close=")">#{roleId}</foreach>
            </script>
            """)
    List<SysRoleOptionVO> selectRoleOptions(@Param("roleIds") Collection<Long> roleIds);

    /** 校验菜单存在：页面可见范围按菜单勾选 */
    @Select("""
            <script>
            SELECT COUNT(1) FROM sys_menu
             WHERE del_flag = 0 AND id IN
            <foreach collection="menuIds" item="menuId" open="(" separator="," close=")">#{menuId}</foreach>
            </script>
            """)
    long countMenusByIds(@Param("menuIds") Collection<Long> menuIds);

    /** 统计存在的权限码数量，用于授权校验 */
    @Select("""
            <script>
            SELECT COUNT(1) FROM sys_permission
             WHERE del_flag = 0 AND perm_code IN
            <foreach collection="permissionCodes" item="code" open="(" separator="," close=")">#{code}</foreach>
            </script>
            """)
    long countPermissionsByCodes(@Param("permissionCodes") Collection<String> permissionCodes);

    /** 按权限码查询权限资源 ID：授权以权限码为原子单位（R-010） */
    @Select("""
            <script>
            SELECT id FROM sys_permission
             WHERE del_flag = 0 AND perm_code IN
            <foreach collection="permissionCodes" item="code" open="(" separator="," close=")">#{code}</foreach>
            </script>
            """)
    List<Long> selectPermissionIdsByCodes(@Param("permissionCodes") Collection<String> permissionCodes);

    /** 统计存在的模块数量，用于模块范围授权校验 */
    @Select("""
            <script>
            SELECT COUNT(1) FROM sys_module
             WHERE del_flag = 0 AND module_code IN
            <foreach collection="moduleCodes" item="code" open="(" separator="," close=")">#{code}</foreach>
            </script>
            """)
    long countModulesByCodes(@Param("moduleCodes") Collection<String> moduleCodes);

    /**
     * 查询全部启用模块编码，按排序号升序。超级管理员模块范围使用，不经过角色模块关联。
     */
    @Select("""
            SELECT module_code
              FROM sys_module
             WHERE del_flag = 0
               AND status = 'ENABLED'
             ORDER BY sort_no, module_code
            """)
    List<String> selectEnabledModuleCodes();

    /** 统计用户是否存在 */
    @Select("SELECT COUNT(1) FROM sys_user WHERE id = #{userId} AND del_flag = 0")
    long countUserById(@Param("userId") Long userId);

    /** 查询用户的岗位角色 ID */
    @Select("SELECT role_id FROM sys_user WHERE id = #{userId} AND del_flag = 0")
    Long selectUserPositionRoleId(@Param("userId") Long userId);

    /** 查询用户的附加角色 ID */
    @Select("SELECT role_id FROM sys_user_role WHERE user_id = #{userId} AND del_flag = 0")
    List<Long> selectUserExtraRoleIds(@Param("userId") Long userId);

    /**
     * 查询多个角色授予的权限码，跨角色去重（R-009、R-010）。
     */
    @Select("""
            <script>
            SELECT DISTINCT p.perm_code
              FROM sys_role_permission rp
              JOIN sys_permission p ON p.id = rp.permission_id AND p.del_flag = 0
             WHERE rp.del_flag = 0
               AND rp.role_id IN
            <foreach collection="roleIds" item="roleId" open="(" separator="," close=")">#{roleId}</foreach>
            </script>
            """)
    List<String> selectPermissionCodesByRoleIds(@Param("roleIds") Collection<Long> roleIds);

    /** 查询单个角色授予的权限码，用于刷新网关授权缓存 */
    @Select("""
            SELECT DISTINCT p.perm_code
              FROM sys_role_permission rp
              JOIN sys_permission p ON p.id = rp.permission_id AND p.del_flag = 0
             WHERE rp.del_flag = 0 AND rp.role_id = #{roleId}
            """)
    List<String> selectPermissionCodesByRoleId(@Param("roleId") Long roleId);

    /** 查询多个角色的可管理模块范围，跨角色去重 */
    @Select("""
            <script>
            SELECT DISTINCT module_code
              FROM sys_role_module
             WHERE del_flag = 0
               AND role_id IN
            <foreach collection="roleIds" item="roleId" open="(" separator="," close=")">#{roleId}</foreach>
             ORDER BY module_code
            </script>
            """)
    List<String> selectModuleCodesByRoleIds(@Param("roleIds") Collection<Long> roleIds);

    /**
     * 状态条件更新（R-034）：仅当当前状态等于旧值时更新，返回更新行数，0 即并发冲突。
     */
    @Update("""
            UPDATE sys_role
               SET status = #{targetStatus},
                   update_by = COALESCE(#{operatorId}, update_by),
                   update_time = CURRENT_TIMESTAMP,
                   version = version + 1
             WHERE id = #{roleId}
               AND status = #{expectedStatus}
               AND del_flag = 0
            """)
    int casUpdateStatus(@Param("roleId") Long roleId,
                        @Param("expectedStatus") String expectedStatus,
                        @Param("targetStatus") String targetStatus,
                        @Param("operatorId") Long operatorId);

    /**
     * 逻辑删除，同时留存操作人与操作时间审计（R-040）。
     */
    @Update("""
            UPDATE sys_role
               SET del_flag = 1,
                   update_by = COALESCE(#{operatorId}, update_by),
                   update_time = CURRENT_TIMESTAMP,
                   version = version + 1
             WHERE id = #{roleId}
               AND del_flag = 0
            """)
    int logicDeleteById(@Param("roleId") Long roleId, @Param("operatorId") Long operatorId);
}
