package com.target.ufs.product.dto.request.product;

import com.target.ufs.common.core.result.PageReq;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 产品分页请求（v2.0.0 调整，API_CONTRACT v1.0.3 #3）。
 *
 * <p><b>v2.0.0 变更</b>：</p>
 * <ul>
 *   <li>新增 {@code crossOrg}：{@code true} 时跨机构查询（需 {@code product:view:cross-org} 权限，
 *       PRODUCT_BACKEND v2.0.1 §3.12 / API_CONTRACT §8.4）</li>
 *   <li>移除 {@code termType}（下移 feature_deposit.deposit_type）</li>
 *   <li>移除 {@code baseRateMin} / {@code baseRateMax}（主表无 baseRate，改由 feature_deposit 查询）</li>
 * </ul>
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ProductPageRequest extends PageReq {

    private String productName;
    private String productStatus;
    private String productType;
    private String productCode;
    private String riskLevel;
    private String termUnit;
    private String minAmountMin;
    private String minAmountMax;
    private String updatedAtStart;
    private String updatedAtEnd;
    private String salesRegion;
    private String customerSegment;
    /** 币种（台账筛选） */
    private String currencyCode;

    /** v2.1 三维筛选 */
    private String lifecycleStage;
    private String approvalStatus;
    private String channelStatus;
    /** 产品目录 ID（自动含子孙目录） */
    private String productCatalogId;

    /**
     * v2.0.0 新增：跨机构查询开关（默认 false，仅按当前用户机构过滤）。
     * <p>true 时需用户有 {@code product:view:cross-org} 权限，否则仍按当前机构过滤。</p>
     */
    private Boolean crossOrg;
}
