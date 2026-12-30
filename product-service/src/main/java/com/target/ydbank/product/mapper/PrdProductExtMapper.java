package com.target.ydbank.product.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.target.ydbank.product.entity.PrdProductExt;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 产品扩展要素数据访问：按产品读取全部要素、按字段更新取值、产品删除时级联逻辑删除。
 * <p>
 * 自定义 SQL 均显式带 {@code del_flag = 0}，逻辑删除条件对注解 SQL 不自动生效。
 */
@Mapper
public interface PrdProductExtMapper extends BaseMapper<PrdProductExt> {

    /**
     * 查询产品的全部扩展要素，按阶段与排序号升序。
     */
    @Select("""
            SELECT * FROM prd_product_ext
             WHERE product_id = #{productId}
               AND del_flag = 0
             ORDER BY stage, sort_no, id
            """)
    List<PrdProductExt> selectByProduct(@Param("productId") Long productId);

    /**
     * 按产品与字段编码更新取值，返回 0 表示该字段尚无记录需新增。
     */
    @Update("""
            UPDATE prd_product_ext
               SET field_value = #{fieldValue},
                   update_by = COALESCE(#{operatorId}, update_by),
                   update_time = CURRENT_TIMESTAMP,
                   version = version + 1
             WHERE product_id = #{productId}
               AND field_code = #{fieldCode}
               AND del_flag = 0
            """)
    int updateValue(@Param("productId") Long productId,
                    @Param("fieldCode") String fieldCode,
                    @Param("fieldValue") String fieldValue,
                    @Param("operatorId") Long operatorId);

    /**
     * 产品逻辑删除时级联逻辑删除其扩展要素。
     */
    @Update("""
            UPDATE prd_product_ext
               SET del_flag = 1,
                   update_by = COALESCE(#{operatorId}, update_by),
                   update_time = CURRENT_TIMESTAMP,
                   version = version + 1
             WHERE product_id = #{productId}
               AND del_flag = 0
            """)
    int logicDeleteByProduct(@Param("productId") Long productId, @Param("operatorId") Long operatorId);
}
