package com.target.ydbank.product.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.target.ydbank.product.entity.PrdAuditLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 产品审计日志数据访问：只增不改不删（《全局规约》6.6）。
 */
@Mapper
public interface PrdAuditLogMapper extends BaseMapper<PrdAuditLog> {

    /**
     * 查询模块最近操作动态，产品看板「最近操作动态」使用。
     */
    @Select("""
            SELECT * FROM prd_audit_log
             WHERE module_code = #{moduleCode} AND del_flag = 0
             ORDER BY operate_time DESC, id DESC
             LIMIT #{limit}
            """)
    List<PrdAuditLog> selectRecent(@Param("moduleCode") String moduleCode, @Param("limit") int limit);

    /**
     * 查询目标对象最近操作记录，按操作时间倒序。
     */
    @Select("""
            SELECT * FROM prd_audit_log
             WHERE target_type = #{targetType} AND target_id = #{targetId} AND del_flag = 0
             ORDER BY operate_time DESC, id DESC
             LIMIT #{limit}
            """)
    List<PrdAuditLog> selectByTarget(@Param("targetType") String targetType,
                                     @Param("targetId") String targetId,
                                     @Param("limit") int limit);
}
