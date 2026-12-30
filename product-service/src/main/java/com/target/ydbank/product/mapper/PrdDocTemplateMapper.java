package com.target.ydbank.product.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.target.ydbank.product.entity.PrdDocTemplate;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * 文档模板数据访问：模板编码唯一统计与状态条件更新（R-034）。
 */
@Mapper
public interface PrdDocTemplateMapper extends BaseMapper<PrdDocTemplate> {

    /**
     * 模板编码计数，全局唯一（含已删除记录，编码不复用）。
     */
    @Select("""
            SELECT COUNT(1) FROM prd_doc_template
             WHERE template_code = #{templateCode}
            """)
    int countByCode(@Param("templateCode") String templateCode);

    /**
     * 状态条件更新：未命中旧状态即判定并发冲突（R-034）。
     */
    @Update("""
            UPDATE prd_doc_template
               SET status = #{targetStatus},
                   update_by = COALESCE(#{operatorId}, update_by),
                   update_time = CURRENT_TIMESTAMP,
                   version = version + 1
             WHERE id = #{templateId}
               AND status = #{expectedStatus}
               AND del_flag = 0
            """)
    int casUpdateStatus(@Param("templateId") Long templateId,
                        @Param("expectedStatus") String expectedStatus,
                        @Param("targetStatus") String targetStatus,
                        @Param("operatorId") Long operatorId);
}
