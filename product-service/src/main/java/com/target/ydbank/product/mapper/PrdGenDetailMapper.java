package com.target.ydbank.product.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.target.ydbank.product.entity.PrdGenDetail;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 文件生成明细数据访问：批次明细查询、产品可用附件查询与失败明细续生成复位。
 * <p>
 * 自定义 SQL 均显式带 {@code del_flag = 0}，逻辑删除条件对注解 SQL 不自动生效。
 */
@Mapper
public interface PrdGenDetailMapper extends BaseMapper<PrdGenDetail> {

    /**
     * 查询批次内全部明细，按附件编码与创建顺序排列。
     */
    @Select("""
            SELECT * FROM prd_gen_detail
             WHERE batch_id = #{batchId}
               AND del_flag = 0
             ORDER BY attach_code, id
            """)
    List<PrdGenDetail> selectByBatch(@Param("batchId") Long batchId);

    /**
     * 查询产品生成成功或上传成功的附件明细，按附件编码、创建顺序倒序，最新记录在前。
     */
    @Select("""
            SELECT * FROM prd_gen_detail
             WHERE product_id = #{productId}
               AND status = 'SUCCESS'
               AND del_flag = 0
             ORDER BY attach_code, id DESC
            """)
    List<PrdGenDetail> selectSuccessByProduct(@Param("productId") Long productId);

    /**
     * 续生成复位：批次内失败明细重置为待执行并递增重试次数（R-028）。
     */
    @Update("""
            UPDATE prd_gen_detail
               SET status = 'PENDING',
                   fail_reason = NULL,
                   retry_count = retry_count + 1,
                   start_time = NULL,
                   end_time = NULL,
                   update_by = COALESCE(#{operatorId}, update_by),
                   update_time = CURRENT_TIMESTAMP,
                   version = version + 1
             WHERE batch_id = #{batchId}
               AND status = 'FAILED'
               AND del_flag = 0
            """)
    int resetFailedByBatch(@Param("batchId") Long batchId, @Param("operatorId") Long operatorId);

    /**
     * 文件删除同步失效生成明细：按产品与文件 ID 逻辑删除（《产品中心》11.7）。
     */
    @Update("""
            UPDATE prd_gen_detail
               SET del_flag = 1,
                   update_by = COALESCE(#{operatorId}, update_by),
                   update_time = CURRENT_TIMESTAMP,
                   version = version + 1
             WHERE product_id = #{productId}
               AND file_id = #{fileId}
               AND del_flag = 0
            """)
    int logicDeleteByFileId(@Param("productId") Long productId, @Param("fileId") Long fileId,
                            @Param("operatorId") Long operatorId);
}
