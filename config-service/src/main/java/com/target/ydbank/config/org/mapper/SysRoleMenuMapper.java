package com.target.ydbank.config.org.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.target.ydbank.config.org.entity.SysRoleMenu;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 角色菜单授权数据访问：页面可见范围。
 */
@Mapper
public interface SysRoleMenuMapper extends BaseMapper<SysRoleMenu> {

    /** 查询角色已授权的菜单 ID */
    @Select("SELECT menu_id FROM sys_role_menu WHERE role_id = #{roleId} AND del_flag = 0")
    List<Long> selectMenuIdsByRoleId(@Param("roleId") Long roleId);

    /** 逻辑删除角色的全部菜单授权，用于授权整体替换 */
    @Update("""
            UPDATE sys_role_menu
               SET del_flag = 1,
                   update_by = COALESCE(#{operatorId}, update_by),
                   update_time = CURRENT_TIMESTAMP,
                   version = version + 1
             WHERE role_id = #{roleId}
               AND del_flag = 0
            """)
    int logicDeleteByRoleId(@Param("roleId") Long roleId, @Param("operatorId") Long operatorId);
}
