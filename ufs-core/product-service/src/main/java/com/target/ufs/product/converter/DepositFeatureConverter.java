package com.target.ufs.product.converter;

import com.target.ufs.product.entity.feature.AurumProductFeatureDeposit;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;

/**
 * 存款特性集 Entity ↔ VO 转换（v2.0.0 新增，PRODUCT_BACKEND v2.0.1 §7.3）。
 */
@Component
public class DepositFeatureConverter {

    public AurumProductFeatureDeposit toVO(AurumProductFeatureDeposit entity) {
        return entity;
    }

    public AurumProductFeatureDeposit toEntity(AurumProductFeatureDeposit vo) {
        return vo;
    }

    public List<AurumProductFeatureDeposit> toVOList(List<AurumProductFeatureDeposit> entities) {
        return entities == null ? Collections.emptyList() : entities;
    }
}
