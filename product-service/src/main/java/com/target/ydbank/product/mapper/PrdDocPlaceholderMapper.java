package com.target.ydbank.product.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.target.ydbank.product.entity.PrdDocPlaceholder;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 文档模板占位符数据访问：清单查询、未映射计数与重新扫描时的整体失效。
 * <p>
 * 自定义 SQL 均显式带 {@code del_flag = 0}，逻辑删除条件对注解 SQL 不自动生效。
 */
@Mapper
public interface PrdDocPlaceholderMapper extends BaseMapper<PrdDocPlaceholder> {

    /**
     * 查询模板全部占位符，按排序号与创建顺序排列。
     */
    @Select("""
            SELECT * FROM prd_doc_placeholder
             WHERE template_id = #{templateId}
               AND del_flag = 0
             ORDER BY sort_no, id
            """)
    List<PrdDocPlaceholder> selectByTemplate(@Param("templateId") Long templateId);

    /**
     * 未完成映射的占位符数量，大于 0 时模板不可启用（《产品中心》11.6）。
     */
    @Select("""
            SELECT COUNT(1) FROM prd_doc_placeholder
             WHERE template_id = #{templateId}
               AND mapped_flag = 0
               AND del_flag = 0
            """)
    int countUnmapped(@Param("templateId") Long templateId);

    /**
     * 占位符总数，供列表展示映射进度。
     */
    @Select("""
            SELECT COUNT(1) FROM prd_doc_placeholder
             WHERE template_id = #{templateId}
               AND del_flag = 0
            """)
    int countByTemplate(@Param("templateId") Long templateId);

    /**
     * 重新扫描时整体失效旧清单（逻辑删除，保留审计痕迹）。
     */
    @Update("""
            UPDATE prd_doc_placeholder
               SET del_flag = 1,
                   update_by = COALESCE(#{operatorId}, update_by),
                   update_time = CURRENT_TIMESTAMP,
                   version = version + 1
             WHERE template_id = #{templateId}
               AND del_flag = 0
            """)
    int logicDeleteByTemplate(@Param("templateId") Long templateId, @Param("operatorId") Long operatorId);

    /**
     * 取数逻辑变更后重置全部映射：结果字段已变化，旧映射不再可用。
     */
    @Update("""
            UPDATE prd_doc_placeholder
               SET field_code = NULL,
                   mapped_flag = 0,
                   update_by = COALESCE(#{operatorId}, update_by),
                   update_time = CURRENT_TIMESTAMP,
                   version = version + 1
             WHERE template_id = #{templateId}
               AND del_flag = 0
            """)
    int resetMappingByTemplate(@Param("templateId") Long templateId, @Param("operatorId") Long operatorId);
}
