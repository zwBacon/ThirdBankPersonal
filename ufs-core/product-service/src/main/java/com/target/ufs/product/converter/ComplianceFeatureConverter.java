package com.target.ufs.product.converter;

import com.target.ufs.product.entity.feature.AurumProductFeatureCompliance;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;

/**
 * 合规特性集 Entity ↔ VO 转换（v2.0.0 新增，PRODUCT_BACKEND v2.0.1 §7.3）。
 *
 * <p>含 FEATURE_CONFIG_CONTRACT v1.0.2 §0.1.1 的 8 字段（complianceOfficerId / complianceOfficerName /
 * riskLevelBiz / requireDoubleReview / regulatoryReportType / needSuitabilityAssessment /
 * riskStatement / specialNote）。当前 VO 与 Entity 同构，直接引用。</p>
 */
@Component
public class ComplianceFeatureConverter {

    public AurumProductFeatureCompliance toVO(AurumProductFeatureCompliance entity) {
        return entity;
    }

    public AurumProductFeatureCompliance toEntity(AurumProductFeatureCompliance vo) {
        return vo;
    }

    public List<AurumProductFeatureCompliance> toVOList(List<AurumProductFeatureCompliance> entities) {
        return entities == null ? Collections.emptyList() : entities;
    }
}
