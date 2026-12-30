package com.target.ydbank.config.org.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.target.ydbank.config.org.entity.SysUserRole;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 用户附加角色数据访问：用户最终权限为岗位角色与附加角色并集（R-009）。
 */
@Mapper
public interface SysUserRoleMapper extends BaseMapper<SysUserRole> {

    /** 查询用户的附加角色 ID */
    @Select("SELECT role_id FROM sys_user_role WHERE user_id = #{userId} AND del_flag = 0")
    List<Long> selectRoleIdsByUserId(@Param("userId") Long userId);

    /** 逻辑删除用户的全部附加角色，用于分配附加角色时整体替换 */
    @Update("""
            UPDATE sys_user_role
               SET del_flag = 1,
                   update_by = COALESCE(#{operatorId}, update_by),
                   update_time = CURRENT_TIMESTAMP,
                   version = version + 1
             WHERE user_id = #{userId}
               AND del_flag = 0
            """)
    int logicDeleteByUserId(@Param("userId") Long userId, @Param("operatorId") Long operatorId);
}
