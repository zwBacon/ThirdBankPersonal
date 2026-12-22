package com.target.ufs.product.featureconfig;

import java.util.List;

/**
 * Schema 装配器（v2.0.0 新增）。
 *
 * <p>按 productType 装配 {@link FeatureConfig}（steps + 4 特性集）。</p>
 *
 * <p>v2.4 变更：</p>
 * <ul>
 *   <li>步骤字段按 {@code applicableProductTypes} 过滤（由 {@link SchemaRegistry} 完成）</li>
 *   <li>注入运行时默认值（创建人 / 归属部门 / 产品条线 / 产品大类 / 产品子类）</li>
 * </ul>
 */
public final class FeatureConfigProvider {

    private FeatureConfigProvider() {
    }

    private static final String SET_BIZ = "biz";

    /**
     * 兼容旧调用（无运行时默认值）。
     */
    public static FeatureConfig build(String productType) {
        return build(productType, null, null);
    }

    /**
     * 完整装配：注入运行时默认值。
     *
     * @param productType 产品类型
     * @param creatorName 创建人姓名（来自 UserContext）
     * @param deptName    归属部门（来自 UserContext）
     */
    public static FeatureConfig build(String productType, String creatorName, String deptName) {
        FeatureConfig config = new FeatureConfig();

        config.setSteps(List.of(
                buildStep(StepKeyEnum.STEP_1_IDENTITY, 1, productType, creatorName, deptName),
                buildStep(StepKeyEnum.STEP_2_CLASSIFICATION, 2, productType, creatorName, deptName),
                buildStep(StepKeyEnum.STEP_3_SUITABILITY, 3, productType, creatorName, deptName),
                buildStep(StepKeyEnum.STEP_4_ISSUANCE, 4, productType, creatorName, deptName),
                buildStep(StepKeyEnum.STEP_5_COMPLIANCE, 5, productType, creatorName, deptName)
        ));

        // 产品信息补充页：统一挂在 biz 特性集下，由 fieldGroup 呈现 M1~M7 七个模块
        config.setFeatureSets(List.of(
                FeatureConfig.FeatureSetConfig.of(SET_BIZ, "产品信息补充",
                        SchemaRegistry.fieldsByProductTypeAndSet(productType, SET_BIZ))
        ));
        return config;
    }

    /**
     * 按 StepKey 装配单个步骤（含 fields + 运行时默认值）。
     */
    private static FeatureConfig.StepConfig buildStep(StepKeyEnum stepKey, int order,
                                                       String productType,
                                                       String creatorName,
                                                       String deptName) {
        List<ProductFieldConfig> fields =
                SchemaRegistry.fieldsByProductTypeAndStep(productType, stepKey.getCode());

        for (ProductFieldConfig f : fields) {
            applyRuntimeDefault(f, productType, creatorName, deptName);
        }

        return FeatureConfig.StepConfig.of(
                stepKey.getCode(),
                stepKey.getDesc(),
                order,
                fields
        );
    }

    /**
     * 运行时默认值注入。
     * <p>仅当字段 {@code defaultValue == null} 时注入，避免覆盖静态 Schema 里显式配置的默认值。</p>
     */
    private static void applyRuntimeDefault(ProductFieldConfig f,
                                             String productType,
                                             String creatorName,
                                             String deptName) {
        if (f.getDefaultValue() != null) return;

        switch (f.getKey()) {
            case "createdBy":
                if (creatorName != null) f.setDefaultValue(creatorName);
                break;
            case "ownerDeptCode":
                if (deptName != null) f.setDefaultValue(deptName);
                break;
            case "businessLine":
                f.setDefaultValue(businessLineOf(productType));
                break;
            case "productCategory":
                f.setDefaultValue(productCategoryOf(productType));
                break;
            case "productType":
                if (productType != null) f.setDefaultValue(productType);
                break;
            default:
                // 无运行时默认值
                break;
        }
    }

    /**
     * 产品类型 → 产品条线映射（默认全部为存款条线，后续按需扩展）。
     */
    private static String businessLineOf(String productType) {
        if (productType == null) return "DEPOSIT";
        // 目前所有 6 种产品类型均属存款条线；预留 LOAN/WEALTH 扩展
        switch (productType) {
            case "LOAN_PRODUCT":
                return "LOAN";
            case "WEALTH_PRODUCT":
                return "WEALTH";
            default:
                return "DEPOSIT";
        }
    }

    /**
     * 产品类型 → 产品大类映射（默认 DEPOSIT）。
     */
    private static String productCategoryOf(String productType) {
        if (productType == null) return "DEPOSIT";
        switch (productType) {
            case "LOAN_PRODUCT":
                return "LOAN";
            case "WEALTH_PRODUCT":
                return "WEALTH";
            default:
                return "DEPOSIT";
        }
    }
}
