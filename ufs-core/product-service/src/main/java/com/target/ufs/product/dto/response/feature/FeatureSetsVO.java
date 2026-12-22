package com.target.ufs.product.dto.response.feature;

import com.target.ufs.product.entity.feature.AurumProductFeatureBiz;
import com.target.ufs.product.entity.feature.AurumProductFeatureCompliance;
import com.target.ufs.product.entity.feature.AurumProductFeatureDeposit;
import com.target.ufs.product.entity.feature.AurumProductFeatureIssuer;
import lombok.Data;

/**
 * 4 特性集响应（API_CONTRACT v1.0.3 §5 FeatureSets）。
 *
 * <p>对应接口：{@code GET /products/{id}/feature-sets}（#17）。</p>
 * <p>每个 set 允许为 {@code null}（新创建产品可能尚未填齐 4 段；P0-5 裁决：允许部分缺失）。</p>
 */
@Data
public class FeatureSetsVO {

    private AurumProductFeatureBiz biz;

    private AurumProductFeatureIssuer issuer;

    private AurumProductFeatureCompliance compliance;

    private AurumProductFeatureDeposit deposit;
}
