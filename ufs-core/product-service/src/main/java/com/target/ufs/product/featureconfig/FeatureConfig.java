package com.target.ufs.product.featureconfig;

import lombok.Data;

import java.util.List;

/**
 * Schema 根结构（PRODUCT_BACKEND v2.0.1 §3.8）。
 *
 * <p>由 {@code GET /products/feature-config?productType=...}（API_CONTRACT v1.0.3 #15）返回。</p>
 */
@Data
public class FeatureConfig {

    /** 5 步步骤（identity / orgChannel / termAmount / access / rate） */
    private List<StepConfig> steps;

    /** 4 特性集 */
    private List<FeatureSetConfig> featureSets;

    @Data
    public static class StepConfig {
        /** StepKeyEnum.code */
        private String stepKey;
        private String stepName;
        private Integer order;

        /** v2.3.0 修复：该步骤下的主表字段清单（按 order 升序；group == stepKey 且 phase == 'create'） */
        private List<ProductFieldConfig> fields;

        public static StepConfig of(String stepKey, String stepName, Integer order) {
            StepConfig s = new StepConfig();
            s.setStepKey(stepKey);
            s.setStepName(stepName);
            s.setOrder(order);
            return s;
        }

        public static StepConfig of(String stepKey, String stepName, Integer order, List<ProductFieldConfig> fields) {
            StepConfig s = of(stepKey, stepName, order);
            s.setFields(fields);
            return s;
        }
    }

    @Data
    public static class FeatureSetConfig {
        /** 'biz' | 'issuer' | 'compliance' | 'deposit' */
        private String setCode;
        private String setName;
        private List<ProductFieldConfig> fields;

        public static FeatureSetConfig of(String setCode, String setName, List<ProductFieldConfig> fields) {
            FeatureSetConfig s = new FeatureSetConfig();
            s.setSetCode(setCode);
            s.setSetName(setName);
            s.setFields(fields);
            return s;
        }
    }
}
