package com.target.ydbank.config.org.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.target.ydbank.config.org.dto.SysPermissionOptionVO;
import com.target.ydbank.config.org.dto.SysPermissionRoleVO;
import com.target.ydbank.config.org.entity.SysPermission;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 权限资源数据访问：权限资源由启动扫描注解注册，不可手工新增；权限码由代码定义不可修改（R-012）。
 */
@Mapper
public interface SysPermissionMapper extends BaseMapper<SysPermission> {

    /**
     * 查询权限资源清单，按所属页面分组展示使用；可按模块过滤。
     */
    @Select("""
            <script>
            SELECT p.perm_code AS perm_code, p.perm_name AS perm_name, p.perm_type AS perm_type,
                   p.menu_id AS menu_id, m.menu_name AS menu_name, p.status AS status
              FROM sys_permission p
              LEFT JOIN sys_menu m ON m.id = p.menu_id AND m.del_flag = 0
             WHERE p.del_flag = 0
            <if test="moduleCode != null and moduleCode != ''">AND p.module_code = #{moduleCode}</if>
             ORDER BY p.menu_id NULLS FIRST, p.perm_code
            </script>
            """)
    List<SysPermissionOptionVO> selectPermissionOptions(@Param("moduleCode") String moduleCode);

    /**
     * 查询全部启用中的权限码。超级管理员权限集合使用，不经过角色权限关联。
     */
    @Select("""
            SELECT perm_code
              FROM sys_permission
             WHERE del_flag = 0
               AND status = 'ENABLED'
             ORDER BY perm_code
            """)
    List<String> selectEnabledPermCodes();

    /** 按权限码查询权限资源，用于扫描注册时判断是否已注册 */
    @Select("SELECT * FROM sys_permission WHERE perm_code = #{permCode} AND del_flag = 0")
    SysPermission selectByPermCode(@Param("permCode") String permCode);

    /** 查询引用该权限资源的角色 */
    @Select("""
            SELECT r.id AS role_id, r.role_code AS role_code, r.role_name AS role_name, r.status AS status
              FROM sys_role_permission rp
              JOIN sys_role r ON r.id = rp.role_id AND r.del_flag = 0
             WHERE rp.del_flag = 0 AND rp.permission_id = #{permissionId}
             ORDER BY r.id
            """)
    List<SysPermissionRoleVO> selectReferencedRoles(@Param("permissionId") Long permissionId);

    /**
     * 状态条件更新（R-034）：停用后网关拦截返回 423（R-013）。
     */
    @Update("""
            UPDATE sys_permission
               SET status = #{targetStatus},
                   update_by = COALESCE(#{operatorId}, update_by),
                   update_time = CURRENT_TIMESTAMP,
                   version = version + 1
             WHERE id = #{permissionId}
               AND status = #{expectedStatus}
               AND del_flag = 0
            """)
    int casUpdateStatus(@Param("permissionId") Long permissionId,
                        @Param("expectedStatus") String expectedStatus,
                        @Param("targetStatus") String targetStatus,
                        @Param("operatorId") Long operatorId);
}
