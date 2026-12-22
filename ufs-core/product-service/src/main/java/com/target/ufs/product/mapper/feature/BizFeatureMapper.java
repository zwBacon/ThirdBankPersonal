package com.target.ufs.product.mapper.feature;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.target.ufs.product.entity.feature.AurumProductFeatureBiz;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/**
 * 产品业务特性集 Mapper。
 *
 * <p>v2.0.0 新增：</p>
 * <ul>
 *   <li>{@link #softDeleteByProductId} —— 级联软删（PRODUCT_BACKEND §11.7）</li>
 *   <li>{@link #copyFromSource} —— 复制产品时 INSERT ... SELECT（PRODUCT_BACKEND §11.8）</li>
 * </ul>
 */
@Mapper
public interface BizFeatureMapper extends BaseMapper<AurumProductFeatureBiz> {

    /**
     * 按 product_id 软删（级联软删使用，PRODUCT_BACKEND v2.0.1 §11.7）。
     * <p>用 @Update 直接 SQL 避免 MP 逐行 select + update 产生的 2N 次 SQL。</p>
     */
    @Update("UPDATE aurum_product_feature_biz " +
            "SET deleted_flag = '1', " +
            "    updated_by = #{operatorId}, " +
            "    updated_at = #{now}, " +
            "    version = version + 1 " +
            "WHERE product_id = #{productId} AND deleted_flag = '0'")
    int softDeleteByProductId(@Param("productId") String productId,
                              @Param("operatorId") String operatorId,
                              @Param("now") String now);

    /**
     * 从源产品复制特性集到新产品（PRODUCT_BACKEND v2.0.1 §11.8）。
     * <p>INSERT ... SELECT：显式列字段（禁 SELECT *，防 schema 漂移）；</p>
     * <p>源数据的 id / product_id / created_by / created_at / updated_by / updated_at / deleted_flag / version 全部替换。</p>
     */
    @Insert("INSERT INTO aurum_product_feature_biz (" +
            "  product_id, " +
            "  product_short_name_en, product_alias, product_level, product_serial_no, " +
            "  dev_department, min_holding_period, raise_start_date, raise_end_date, " +
            "  status_effective_date, early_termination_party, supported_currencies, " +
            "  max_per_customer, sale_channels, service_channels, service_region, " +
            "  sale_time_rule, online_sign_supported, is_agency_sale, pricing_mode, " +
            "  base_rate_type, management_fee_rate, custody_fee_rate, sales_service_fee_rate, " +
            "  subscription_fee_rate, redemption_fee_rate, excess_performance_fee, " +
            "  fee_calc_base, fee_charge_timing, has_early_termination_fee, other_one_time_fee, " +
            "  open_frequency, subscription_confirm_ttl, redemption_arrival_ttl, " +
            "  large_redemption_rule, support_sip, trail_referral_rule, statement_generation_flag, " +
            "  notification_template_id, contract_template_id, prospectus_version, " +
            "  maturity_limit, subscription_redemption_arrangement, raise_mode, sales_region_extended, " +
            "  created_by, created_at, updated_by, updated_at, deleted_flag, version " +
            ") SELECT " +
            "  CAST(#{newProductId} AS varchar), " +
            "  product_short_name_en, product_alias, product_level, product_serial_no, " +
            "  dev_department, min_holding_period, raise_start_date, raise_end_date, " +
            "  status_effective_date, early_termination_party, supported_currencies, " +
            "  max_per_customer, sale_channels, service_channels, service_region, " +
            "  sale_time_rule, online_sign_supported, is_agency_sale, pricing_mode, " +
            "  base_rate_type, management_fee_rate, custody_fee_rate, sales_service_fee_rate, " +
            "  subscription_fee_rate, redemption_fee_rate, excess_performance_fee, " +
            "  fee_calc_base, fee_charge_timing, has_early_termination_fee, other_one_time_fee, " +
            "  open_frequency, subscription_confirm_ttl, redemption_arrival_ttl, " +
            "  large_redemption_rule, support_sip, trail_referral_rule, statement_generation_flag, " +
            "  notification_template_id, contract_template_id, prospectus_version, " +
            "  maturity_limit, subscription_redemption_arrangement, raise_mode, sales_region_extended, " +
            "  CAST(#{operatorId} AS varchar), #{now}, CAST(#{operatorId} AS varchar), #{now}, '0', 1 " +
            "FROM aurum_product_feature_biz " +
            "WHERE product_id = CAST(#{sourceProductId} AS varchar) AND deleted_flag = '0'")
    int copyFromSource(@Param("sourceProductId") Long sourceProductId,
                       @Param("newProductId") Long newProductId,
                       @Param("operatorId") Long operatorId,
                       @Param("now") String now);
}
