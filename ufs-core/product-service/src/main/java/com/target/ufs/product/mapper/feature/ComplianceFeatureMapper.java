package com.target.ufs.product.mapper.feature;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.target.ufs.product.entity.feature.AurumProductFeatureCompliance;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/**
 * 产品合规特性集 Mapper。
 *
 * <p>v2.0.0 新增：级联软删 / 复制（PRODUCT_BACKEND v2.0.1 §11.7 / §11.8）。</p>
 */
@Mapper
public interface ComplianceFeatureMapper extends BaseMapper<AurumProductFeatureCompliance> {

    @Update("UPDATE aurum_product_feature_compliance " +
            "SET deleted_flag = '1', " +
            "    updated_by = #{operatorId}, " +
            "    updated_at = #{now}, " +
            "    version = version + 1 " +
            "WHERE product_id = #{productId} AND deleted_flag = '0'")
    int softDeleteByProductId(@Param("productId") String productId,
                              @Param("operatorId") String operatorId,
                              @Param("now") String now);

    @Insert("INSERT INTO aurum_product_feature_compliance (" +
            "  product_id, " +
            "  is_cash_management, is_nav_based, risk_assess_date, principal_loss_desc, " +
            "  qualified_investor_scope, is_private_bank_only, accounting_category_code, " +
            "  gl_sl_mapping_rule, is_on_balance_sheet, currency_accounting_mode, " +
            "  disclosure_frequency, aml_risk_level, is_deposit_insurance, " +
            "  is_wealth_registration, product_active_flag, investment_direction, " +
            "  investment_scope, investment_ratio_limit, asset_liquidity, leverage_info, " +
            "  structure_complexity, issuer_credit_status, peer_performance, " +
            "  historical_volatility, risk_rating_model_version, " +
            "  compliance_officer_id, compliance_officer_name, risk_level_biz, " +
            "  require_double_review, regulatory_report_type, need_suitability_assessment, " +
            "  risk_statement, special_note, " +
            "  created_by, created_at, updated_by, updated_at, deleted_flag, version " +
            ") SELECT " +
            "  CAST(#{newProductId} AS varchar), " +
            "  is_cash_management, is_nav_based, risk_assess_date, principal_loss_desc, " +
            "  qualified_investor_scope, is_private_bank_only, accounting_category_code, " +
            "  gl_sl_mapping_rule, is_on_balance_sheet, currency_accounting_mode, " +
            "  disclosure_frequency, aml_risk_level, is_deposit_insurance, " +
            "  is_wealth_registration, product_active_flag, investment_direction, " +
            "  investment_scope, investment_ratio_limit, asset_liquidity, leverage_info, " +
            "  structure_complexity, issuer_credit_status, peer_performance, " +
            "  historical_volatility, risk_rating_model_version, " +
            "  compliance_officer_id, compliance_officer_name, risk_level_biz, " +
            "  require_double_review, regulatory_report_type, need_suitability_assessment, " +
            "  risk_statement, special_note, " +
            "  CAST(#{operatorId} AS varchar), #{now}, CAST(#{operatorId} AS varchar), #{now}, '0', 1 " +
            "FROM aurum_product_feature_compliance " +
            "WHERE product_id = CAST(#{sourceProductId} AS varchar) AND deleted_flag = '0'")
    int copyFromSource(@Param("sourceProductId") Long sourceProductId,
                       @Param("newProductId") Long newProductId,
                       @Param("operatorId") Long operatorId,
                       @Param("now") String now);
}
