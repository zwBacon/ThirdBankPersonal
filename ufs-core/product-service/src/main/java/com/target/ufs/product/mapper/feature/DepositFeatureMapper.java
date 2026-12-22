package com.target.ufs.product.mapper.feature;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.target.ufs.product.entity.feature.AurumProductFeatureDeposit;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/**
 * 产品存款特性集 Mapper。
 *
 * <p>v2.0.0 新增：级联软删 / 复制（PRODUCT_BACKEND v2.0.1 §11.7 / §11.8）。</p>
 */
@Mapper
public interface DepositFeatureMapper extends BaseMapper<AurumProductFeatureDeposit> {

    @Update("UPDATE aurum_product_feature_deposit " +
            "SET deleted_flag = '1', " +
            "    updated_by = #{operatorId}, " +
            "    updated_at = #{now}, " +
            "    version = version + 1 " +
            "WHERE product_id = #{productId} AND deleted_flag = '0'")
    int softDeleteByProductId(@Param("productId") String productId,
                              @Param("operatorId") String operatorId,
                              @Param("now") String now);

    @Insert("INSERT INTO aurum_product_feature_deposit (" +
            "  product_id, " +
            "  is_structured, is_early_withdraw, early_withdraw_penalty, is_transferable, " +
            "  is_pledgeable, is_auto_renew, derivative_trade_purpose, " +
            "  deposit_type, deposit_term_variety, rate_type, exec_rate, rate_float_ratio, " +
            "  interest_calc_mode, interest_calc_freq, interest_pay_mode, interest_pay_cycle, " +
            "  early_withdraw_rule, early_withdraw_penalty_ratio, is_partial_withdraw, " +
            "  min_remaining_amount, renew_term, renew_rate_type, notice_period_days, " +
            "  can_issue_certificate, cash_withdraw_scope, is_registered, certificate_type, " +
            "  is_reportable, dormant_account_rule, is_large_certificate, large_cert_transfer_rule, " +
            "  structured_guarantee_type, fx_account_type, " +
            "  underlying_type, underlying_code, derivative_type, option_structure, " +
            "  strike_price, profit_structure_desc, guaranteed_return_rate, max_return_rate, " +
            "  observation_period, has_non_executable_condition, derivative_notional, " +
            "  derivative_counterparty, has_knock_in_out, knock_in_out_config, " +
            "  created_by, created_at, updated_by, updated_at, deleted_flag, version " +
            ") SELECT " +
            "  CAST(#{newProductId} AS varchar), " +
            "  is_structured, is_early_withdraw, early_withdraw_penalty, is_transferable, " +
            "  is_pledgeable, is_auto_renew, derivative_trade_purpose, " +
            "  deposit_type, deposit_term_variety, rate_type, exec_rate, rate_float_ratio, " +
            "  interest_calc_mode, interest_calc_freq, interest_pay_mode, interest_pay_cycle, " +
            "  early_withdraw_rule, early_withdraw_penalty_ratio, is_partial_withdraw, " +
            "  min_remaining_amount, renew_term, renew_rate_type, notice_period_days, " +
            "  can_issue_certificate, cash_withdraw_scope, is_registered, certificate_type, " +
            "  is_reportable, dormant_account_rule, is_large_certificate, large_cert_transfer_rule, " +
            "  structured_guarantee_type, fx_account_type, " +
            "  underlying_type, underlying_code, derivative_type, option_structure, " +
            "  strike_price, profit_structure_desc, guaranteed_return_rate, max_return_rate, " +
            "  observation_period, has_non_executable_condition, derivative_notional, " +
            "  derivative_counterparty, has_knock_in_out, knock_in_out_config, " +
            "  CAST(#{operatorId} AS varchar), #{now}, CAST(#{operatorId} AS varchar), #{now}, '0', 1 " +
            "FROM aurum_product_feature_deposit " +
            "WHERE product_id = CAST(#{sourceProductId} AS varchar) AND deleted_flag = '0'")
    int copyFromSource(@Param("sourceProductId") Long sourceProductId,
                       @Param("newProductId") Long newProductId,
                       @Param("operatorId") Long operatorId,
                       @Param("now") String now);
}
