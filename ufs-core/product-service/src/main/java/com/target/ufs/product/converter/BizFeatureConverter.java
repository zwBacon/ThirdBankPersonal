package com.target.ufs.product.converter;

import com.target.ufs.product.entity.feature.AurumProductFeatureBiz;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;

/**
 * 业务特性集 Entity ↔ VO 转换（v2.0.0 新增，PRODUCT_BACKEND v2.0.1 §7.3）。
 *
 * <p>当前 {@code BizFeatureVO} 与 {@link AurumProductFeatureBiz} 同构（对外直接返回 Entity），
 * Converter 仅保留扩展点；未来如需脱敏 / 字段裁剪，在此集中处理。</p>
 */
@Component
public class BizFeatureConverter {

    public AurumProductFeatureBiz toVO(AurumProductFeatureBiz entity) {
        return entity;
    }

    public AurumProductFeatureBiz toEntity(AurumProductFeatureBiz vo) {
        return vo;
    }

    public List<AurumProductFeatureBiz> toVOList(List<AurumProductFeatureBiz> entities) {
        return entities == null ? Collections.emptyList() : entities;
    }
}
