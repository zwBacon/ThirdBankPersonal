package com.target.ufs.product.featureconfig;

import com.target.ufs.product.common.context.UserContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

/**
 * 字段元数据门面（v2.0.0 新增，PRODUCT_BACKEND v2.0.1 §3.8）。
 *
 * <p>v2.4 变更：注入 {@link UserContext}，用于 {@code getFeatureConfig} 填充运行时默认值。</p>
 */
@Component
@RequiredArgsConstructor
public class ProductFeatureConfig {

    private final UserContext userContext;

    /**
     * 按 productType 返回字段白名单（key 集合）。
     */
    public Set<String> getFieldWhitelist(String productType) {
        return SchemaRegistry.whitelistByProductType(productType);
    }

    /**
     * 按 productType 返回向导 Schema（含运行时默认值）。
     */
    public FeatureConfig getFeatureConfig(String productType) {
        return FeatureConfigProvider.build(
                productType,
                userContext.getOperatorName(),
                userContext.getOrgCode()   // 或用 getDeptCode()，按你项目实际字段调整
        );
    }

    /**
     * 按 productType 返回数值校验规则。
     */
    public List<FieldValidation> getFieldValidations(String productType) {
        return FieldValidationProvider.build(productType);
    }

    /**
     * 按 key 查找单个字段元数据（供 check-approval / 内部使用）。
     */
    public ProductFieldConfig getField(String productType, String key) {
        return SchemaRegistry.fieldByKey(productType, key);
    }
}
