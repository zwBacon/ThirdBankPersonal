package com.target.ydbank.config.org.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.target.ydbank.config.org.dto.SysMenuRowVO;
import com.target.ydbank.config.org.entity.SysMenu;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.Collection;
import java.util.List;

/**
 * 菜单数据访问：基础 CRUD 由 {@link BaseMapper} 提供，另含唯一性校验、
 * 引用计数、按角色裁剪可见菜单与权限码到页面的映射查询。
 */
@Mapper
public interface SysMenuMapper extends BaseMapper<SysMenu> {

    /**
     * 查询多个角色已授权的启用可见菜单，按排序号升序。
     */
    @Select("""
            <script>
            SELECT DISTINCT m.id, m.parent_id, m.module_code, m.menu_code, m.menu_name, m.menu_type,
                   m.route_path, m.component, m.icon, m.visible, m.build_status, m.sort_no
              FROM sys_menu m
              JOIN sys_role_menu rm ON rm.menu_id = m.id AND rm.del_flag = 0
             WHERE m.del_flag = 0
               AND m.status = 'ENABLED'
               AND m.visible = 1
               AND rm.role_id IN
            <foreach collection="roleIds" item="roleId" open="(" separator="," close=")">#{roleId}</foreach>
             ORDER BY m.sort_no, m.id
            </script>
            """)
    List<SysMenuRowVO> selectMenusByRoleIds(@Param("roleIds") Collection<Long> roleIds);

    /**
     * 查询全部启用且可见的菜单，不经过角色菜单关联。
     * 超级管理员菜单树使用：全量由 {@code superAdmin} 标志给出，不依赖授权表。
     */
    @Select("""
            SELECT m.id, m.parent_id, m.module_code, m.menu_code, m.menu_name, m.menu_type,
                   m.route_path, m.component, m.icon, m.visible, m.build_status, m.sort_no
              FROM sys_menu m
             WHERE m.del_flag = 0
               AND m.status = 'ENABLED'
               AND m.visible = 1
             ORDER BY m.sort_no, m.id
            """)
    List<SysMenuRowVO> selectAllEnabledMenus();

    /**
     * 统计同编码菜单数，菜单编码全局唯一。
     *
     * @param excludeId 排除的菜单 ID，新增时传 0
     */
    @Select("SELECT COUNT(1) FROM sys_menu WHERE menu_code = #{menuCode} AND del_flag = 0 AND id <> #{excludeId}")
    long countByMenuCode(@Param("menuCode") String menuCode, @Param("excludeId") Long excludeId);

    /** 统计下级菜单数，存在下级时不可删除 */
    @Select("SELECT COUNT(1) FROM sys_menu WHERE parent_id = #{menuId} AND del_flag = 0")
    long countChildren(@Param("menuId") Long menuId);

    /** 统计角色菜单授权引用数，删除菜单前必须解除引用 */
    @Select("SELECT COUNT(1) FROM sys_role_menu WHERE menu_id = #{menuId} AND del_flag = 0")
    long countRoleReferences(@Param("menuId") Long menuId);

    /** 统计挂载在该页面下的权限资源数，存在引用时不可删除 */
    @Select("SELECT COUNT(1) FROM sys_permission WHERE menu_id = #{menuId} AND del_flag = 0")
    long countPermissionReferences(@Param("menuId") Long menuId);

    /** 按菜单编码查询菜单 ID，用于权限注册时解析所属页面 */
    @Select("SELECT id FROM sys_menu WHERE menu_code = #{menuCode} AND del_flag = 0")
    Long selectIdByMenuCode(@Param("menuCode") String menuCode);

    /** 查询模块下的全部菜单，按排序号升序，用于按模块查看菜单树 */
    @Select("SELECT * FROM sys_menu WHERE module_code = #{moduleCode} AND del_flag = 0 ORDER BY sort_no, id")
    List<SysMenu> selectByModuleCode(@Param("moduleCode") String moduleCode);
}
