package com.target.ufs.product.mapper.version;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.target.ufs.product.entity.version.AurumProductVersion;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/**
 * 产品版本 Mapper。
 *
 * <p>v2.0.0 新增：{@link #softDeleteByProductId} —— 级联软删版本表（PRODUCT_BACKEND v2.0.1 §11.7）。</p>
 */
@Mapper
public interface AurumProductVersionMapper extends BaseMapper<AurumProductVersion> {

    /**
     * 按 product_id 软删版本记录（级联软删产品时使用）。
     * <p>版本表与主表解耦；此处业务上需随产品删除，故随主表一并软删。</p>
     */
    @Update("UPDATE aurum_product_version " +
            "SET deleted_flag = '1', " +
            "    updated_by = #{operatorId}, " +
            "    updated_at = #{now}, " +
            "    version = version + 1 " +
            "WHERE product_id = #{productId} AND deleted_flag = '0'")
    int softDeleteByProductId(@Param("productId") String productId,
                              @Param("operatorId") String operatorId,
                              @Param("now") String now);
}
