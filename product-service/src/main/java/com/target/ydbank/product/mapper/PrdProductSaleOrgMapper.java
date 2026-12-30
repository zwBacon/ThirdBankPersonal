package com.target.ydbank.product.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.target.ydbank.product.entity.PrdProductSaleOrg;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 产品可售机构数据访问：上架门禁校验与可售产品视图机构过滤。
 */
@Mapper
public interface PrdProductSaleOrgMapper extends BaseMapper<PrdProductSaleOrg> {

    /**
     * 查询产品的可售机构，按排序号升序。
     */
    @Select("""
            SELECT * FROM prd_product_sale_org
             WHERE product_id = #{productId} AND del_flag = 0
             ORDER BY sort_no, id
            """)
    List<PrdProductSaleOrg> selectByProduct(@Param("productId") Long productId);

    /**
     * 统计产品可售机构数：上架前机构配置校验使用。
     */
    @Select("SELECT COUNT(1) FROM prd_product_sale_org WHERE product_id = #{productId} AND del_flag = 0")
    long countByProduct(@Param("productId") Long productId);

    /**
     * 逻辑删除产品的全部可售机构，保存时先清后写实现整体替换。
     */
    @Update("""
            UPDATE prd_product_sale_org
               SET del_flag = 1,
                   update_by = COALESCE(#{operatorId}, update_by),
                   update_time = CURRENT_TIMESTAMP,
                   version = version + 1
             WHERE product_id = #{productId} AND del_flag = 0
            """)
    int logicDeleteByProduct(@Param("productId") Long productId, @Param("operatorId") Long operatorId);

    /**
     * 按机构查询可售该机构的产品 ID，用于可售产品视图机构过滤。
     */
    @Select("""
            SELECT DISTINCT product_id FROM prd_product_sale_org
             WHERE org_code = #{orgCode} AND del_flag = 0
            """)
    List<Long> selectProductIdsByOrg(@Param("orgCode") String orgCode);
}
