package com.target.ufs.product.converter;

import com.target.ufs.product.entity.feature.AurumProductFeatureIssuer;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;

/**
 * 机构特性集 Entity ↔ VO 转换（v2.0.0 新增，PRODUCT_BACKEND v2.0.1 §7.3）。
 */
@Component
public class IssuerFeatureConverter {

    public AurumProductFeatureIssuer toVO(AurumProductFeatureIssuer entity) {
        return entity;
    }

    public AurumProductFeatureIssuer toEntity(AurumProductFeatureIssuer vo) {
        return vo;
    }

    public List<AurumProductFeatureIssuer> toVOList(List<AurumProductFeatureIssuer> entities) {
        return entities == null ? Collections.emptyList() : entities;
    }
}
