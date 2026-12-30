package com.target.ydbank.product.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.target.ydbank.product.entity.PrdProductFile;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * 产品文件登记簿数据访问：版本号取号、历史版本归档、审批引用标记与逻辑删除（R-032）。
 */
@Mapper
public interface PrdProductFileMapper extends BaseMapper<PrdProductFile> {

    /**
     * 同一产品同一文件编码的最大版本号，无记录返回 0。
     */
    @Select("""
            SELECT COALESCE(MAX(version_no), 0) FROM prd_product_file
             WHERE product_id = #{productId}
               AND file_code = #{fileCode}
            """)
    int selectMaxVersion(@Param("productId") Long productId, @Param("fileCode") String fileCode);

    /**
     * 同名文件生成新版本前，将当前版本归档为历史版本（R-032）。
     */
    @Update("""
            UPDATE prd_product_file
               SET status = 'HISTORY',
                   update_by = COALESCE(#{operatorId}, update_by),
                   update_time = CURRENT_TIMESTAMP,
                   version = version + 1
             WHERE product_id = #{productId}
               AND file_code = #{fileCode}
               AND status = 'ENABLED'
               AND del_flag = 0
            """)
    int archiveEnabledVersions(@Param("productId") Long productId,
                               @Param("fileCode") String fileCode,
                               @Param("operatorId") Long operatorId);

    /**
     * 审批引用标记：提交审批时把产品当前全部文件标记为已引用，此后不可删除（R-032）。
     */
    @Update("""
            UPDATE prd_product_file
               SET ref_flag = 1,
                   update_by = COALESCE(#{operatorId}, update_by),
                   update_time = CURRENT_TIMESTAMP,
                   version = version + 1
             WHERE product_id = #{productId}
               AND status = 'ENABLED'
               AND del_flag = 0
            """)
    int markReferenced(@Param("productId") Long productId, @Param("operatorId") Long operatorId);

    /**
     * 逻辑删除文件登记记录。
     */
    @Update("""
            UPDATE prd_product_file
               SET del_flag = 1,
                   update_by = COALESCE(#{operatorId}, update_by),
                   update_time = CURRENT_TIMESTAMP,
                   version = version + 1
             WHERE id = #{fileId}
               AND del_flag = 0
            """)
    int logicDeleteById(@Param("fileId") Long fileId, @Param("operatorId") Long operatorId);
}
