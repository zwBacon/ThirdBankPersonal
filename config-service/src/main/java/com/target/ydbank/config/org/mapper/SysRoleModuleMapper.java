package com.target.ydbank.config.org.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.target.ydbank.config.org.entity.SysRoleModule;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 角色模块范围授权数据访问。
 */
@Mapper
public interface SysRoleModuleMapper extends BaseMapper<SysRoleModule> {

    /** 查询角色可管理的模块编码 */
    @Select("SELECT module_code FROM sys_role_module WHERE role_id = #{roleId} AND del_flag = 0")
    List<String> selectModuleCodesByRoleId(@Param("roleId") Long roleId);

    /** 逻辑删除角色的全部模块范围授权，用于授权整体替换 */
    @Update("""
            UPDATE sys_role_module
               SET del_flag = 1,
                   update_by = COALESCE(#{operatorId}, update_by),
                   update_time = CURRENT_TIMESTAMP,
                   version = version + 1
             WHERE role_id = #{roleId}
               AND del_flag = 0
            """)
    int logicDeleteByRoleId(@Param("roleId") Long roleId, @Param("operatorId") Long operatorId);
}
