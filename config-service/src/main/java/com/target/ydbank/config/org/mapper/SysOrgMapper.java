package com.target.ydbank.config.org.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.target.ydbank.config.org.entity.SysOrg;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 机构数据访问：基础 CRUD 由 {@link BaseMapper} 提供，另含树形递归查询与状态条件更新。
 * <p>
 * 自定义 SQL 均显式带 {@code del_flag = 0}，逻辑删除条件对注解 SQL 不自动生效。
 */
@Mapper
public interface SysOrgMapper extends BaseMapper<SysOrg> {

    /**
     * 按机构代码统计未删除机构数，含停用机构：机构代码全局唯一，停用后不可复用（R-001）。
     */
    @Select("SELECT COUNT(1) FROM sys_org WHERE org_code = #{orgCode} AND del_flag = 0")
    long countByOrgCode(@Param("orgCode") String orgCode);

    /**
     * 统计下级机构数量。
     */
    @Select("SELECT COUNT(1) FROM sys_org WHERE parent_id = #{orgId} AND del_flag = 0")
    long countChildren(@Param("orgId") Long orgId);

    /**
     * 递归查询机构及其全部下级机构，按层级与排序号升序。
     */
    @Select("""
            WITH RECURSIVE org_subtree AS (
                SELECT * FROM sys_org WHERE id = #{orgId} AND del_flag = 0
                UNION ALL
                SELECT child.* FROM sys_org child
                JOIN org_subtree parent ON child.parent_id = parent.id
                WHERE child.del_flag = 0
            )
            SELECT * FROM org_subtree ORDER BY org_level, sort_no, id
            """)
    List<SysOrg> selectSubtree(@Param("orgId") Long orgId);

    /**
     * 逻辑删除，同时留存操作人与操作时间审计（R-004、R-040）。
     */
    @Update("""
            UPDATE sys_org
               SET del_flag = 1,
                   update_by = COALESCE(#{operatorId}, update_by),
                   update_time = CURRENT_TIMESTAMP,
                   version = version + 1
             WHERE id = #{orgId}
               AND del_flag = 0
            """)
    int logicDeleteById(@Param("orgId") Long orgId, @Param("operatorId") Long operatorId);

    /**
     * 状态条件更新（R-034）：仅当当前状态等于旧值时更新，返回更新行数，0 即并发冲突。
     */
    @Update("""
            UPDATE sys_org
               SET status = #{targetStatus},
                   update_by = COALESCE(#{operatorId}, update_by),
                   update_time = CURRENT_TIMESTAMP,
                   version = version + 1
             WHERE id = #{orgId}
               AND status = #{expectedStatus}
               AND del_flag = 0
            """)
    int casUpdateStatus(@Param("orgId") Long orgId,
                        @Param("expectedStatus") String expectedStatus,
                        @Param("targetStatus") String targetStatus,
                        @Param("operatorId") Long operatorId);

    /**
     * 上级机构调整后，批量刷新下级机构的层级路径与层级。
     *
     * @param newPath     新的层级路径前缀，如 /1/2
     * @param cutFrom     截取旧路径的起始位置（1 开始），即旧路径长度 + 1
     * @param levelDelta  层级增量
     * @param pathPattern 旧路径前缀匹配表达式，如 {@code /1/%}
     * @param operatorId  操作人 userId
     */
    @Update("""
            UPDATE sys_org
               SET org_path = #{newPath} || substring(org_path, #{cutFrom}),
                   org_level = org_level + #{levelDelta},
                   update_by = COALESCE(#{operatorId}, update_by),
                   update_time = CURRENT_TIMESTAMP,
                   version = version + 1
             WHERE org_path LIKE #{pathPattern}
               AND del_flag = 0
            """)
    int updateDescendantPath(@Param("newPath") String newPath,
                             @Param("cutFrom") int cutFrom,
                             @Param("levelDelta") int levelDelta,
                             @Param("pathPattern") String pathPattern,
                             @Param("operatorId") Long operatorId);
}
