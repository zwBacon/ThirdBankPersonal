package com.target.ydbank.config.org.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.target.ydbank.config.org.entity.SysRolePermission;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 角色权限授权数据访问：以权限码为原子单位（R-010）。
 */
@Mapper
public interface SysRolePermissionMapper extends BaseMapper<SysRolePermission> {

    /** 查询角色已授权的权限资源 ID */
    @Select("SELECT permission_id FROM sys_role_permission WHERE role_id = #{roleId} AND del_flag = 0")
    List<Long> selectPermissionIdsByRoleId(@Param("roleId") Long roleId);

    /** 逻辑删除角色的全部权限授权，用于授权整体替换 */
    @Update("""
            UPDATE sys_role_permission
               SET del_flag = 1,
                   update_by = COALESCE(#{operatorId}, update_by),
                   update_time = CURRENT_TIMESTAMP,
                   version = version + 1
             WHERE role_id = #{roleId}
               AND del_flag = 0
            """)
    int logicDeleteByRoleId(@Param("roleId") Long roleId, @Param("operatorId") Long operatorId);
}
