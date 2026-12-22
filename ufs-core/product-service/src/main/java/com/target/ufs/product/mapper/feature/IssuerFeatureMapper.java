package com.target.ufs.product.mapper.feature;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.target.ufs.product.entity.feature.AurumProductFeatureIssuer;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/**
 * 产品机构特性集 Mapper。
 *
 * <p>v2.0.0 新增：级联软删 / 复制（PRODUCT_BACKEND v2.0.1 §11.7 / §11.8）。</p>
 */
@Mapper
public interface IssuerFeatureMapper extends BaseMapper<AurumProductFeatureIssuer> {

    @Update("UPDATE aurum_product_feature_issuer " +
            "SET deleted_flag = '1', " +
            "    updated_by = #{operatorId}, " +
            "    updated_at = #{now}, " +
            "    version = version + 1 " +
            "WHERE product_id = #{productId} AND deleted_flag = '0'")
    int softDeleteByProductId(@Param("productId") String productId,
                              @Param("operatorId") String operatorId,
                              @Param("now") String now);

    @Insert("INSERT INTO aurum_product_feature_issuer (" +
            "  product_id, " +
            "  issuer_credit_code, issuer_fin_code, issuer_name_cn, issuer_name_en, " +
            "  issuer_lei_code, issuer_contact_phone, issuer_web_url, issuer_contact_email, " +
            "  created_by, created_at, updated_by, updated_at, deleted_flag, version " +
            ") SELECT " +
            "  CAST(#{newProductId} AS varchar), " +
            "  issuer_credit_code, issuer_fin_code, issuer_name_cn, issuer_name_en, " +
            "  issuer_lei_code, issuer_contact_phone, issuer_web_url, issuer_contact_email, " +
            "  CAST(#{operatorId} AS varchar), #{now}, CAST(#{operatorId} AS varchar), #{now}, '0', 1 " +
            "FROM aurum_product_feature_issuer " +
            "WHERE product_id = CAST(#{sourceProductId} AS varchar) AND deleted_flag = '0'")
    int copyFromSource(@Param("sourceProductId") Long sourceProductId,
                       @Param("newProductId") Long newProductId,
                       @Param("operatorId") Long operatorId,
                       @Param("now") String now);
}
