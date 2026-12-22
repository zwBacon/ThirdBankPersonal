package com.target.ufs.product.service.feature;

import com.target.ufs.product.dto.request.feature.FeatureSetsUpdateReq;
import com.target.ufs.product.dto.response.feature.FeatureSetsVO;
import com.target.ufs.product.entity.feature.AurumProductFeatureBiz;
import com.target.ufs.product.entity.feature.AurumProductFeatureCompliance;
import com.target.ufs.product.entity.feature.AurumProductFeatureDeposit;
import com.target.ufs.product.entity.feature.AurumProductFeatureIssuer;

/**
 * 4 特性集 Service（v2.0.0 新增，PRODUCT_BACKEND v2.0.1 §6.5）。
 *
 * <p>覆盖 3 个接口：</p>
 * <ul>
 *   <li>{@code GET /products/{id}/feature-sets}（#17）→ {@link #getByProduct}</li>
 *   <li>{@code PUT /products/{id}/feature-sets}（#18）→ {@link #updateFeatureSets}</li>
 *   <li>内部方法：{@link #saveFeatureSets} 供 createProduct 事务内调用（§11.1）</li>
 * </ul>
 */
public interface FeatureSetService {

    /** 查 4 特性集（可能部分为 null，P0-5 裁决） */
    FeatureSetsVO getByProduct(Long productId);

    /** 更新指定 setCode 的特性集（乐观锁 + 白名单过滤） */
    void updateFeatureSets(Long productId, FeatureSetsUpdateReq req, Long operatorId);

    /**
     * 事务内保存 4 特性集（供 {@code createProduct} 调用；P0-5：允许部分缺失）。
     * <p>不在此方法内清缓存；由调用方在事务外统一清（避免事务未提交时清缓存）。</p>
     */
    void saveFeatureSets(Long productId, Long operatorId,
                         AurumProductFeatureBiz biz,
                         AurumProductFeatureIssuer issuer,
                         AurumProductFeatureCompliance compliance,
                         AurumProductFeatureDeposit deposit);
}
