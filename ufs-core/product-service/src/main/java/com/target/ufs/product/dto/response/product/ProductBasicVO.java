package com.target.ufs.product.dto.response.product;

import lombok.Data;

/**
 * 产品基础信息 VO（{@code full-detail.basic} 段，v2.0.0 调整）。
 *
 * <p><b>v2.0.0 变更</b>：</p>
 * <ul>
 *   <li>移除废弃字段（MIGRATION_PLAN v2.0.1 §A.3.3 P0-4 裁决）：
 *       {@code salesVolume} / {@code holdingCustomers}（改聚合查询）/ {@code slogan} / {@code productTags}</li>
 *   <li>新增 v1.0.2 P0-4 字段：{@code isHot} / {@code isRecommended} / {@code detailText} / {@code approvalFlowCode}</li>
 *   <li>新增 v2.0.0 数据权限：{@code ownerOrgCode} / {@code ownerDeptCode}</li>
 *   <li>新增 {@code productType}（用于前端按类型差异化展示）</li>
 *   <li>{@code rate} 语义变更：由 {@code feature_deposit.execRate} 提供（v2.0.0 主表无 {@code baseRate}）</li>
 * </ul>
 */
@Data
public class ProductBasicVO {

    private Long id;
    private String productCode;
    private String productName;
    private String productStatus;
    private String productType;
    private String productCategory;
    private String riskLevel;

    /** v2.1 三维状态 + 目录 */
    private String productCatalogId;
    private String productCatalogName;
    private String lifecycleStage;
    private String approvalStatus;
    private String channelStatus;
    private String blockingNode;
    private String lastOperatedAt;

    /** 执行利率（映射自 {@code feature_deposit.execRate}） */
    private String rate;

    private String termValue;
    private String termUnit;
    private String minAmount;
    private String maxAmount;
    private String currencyCode;

    /** v1.0.2 营销字段 */
    private String summary;
    private String detailText;
    private String heroImageUrl;
    private String isHot;
    private String isRecommended;

    /** v1.0.2 流程字段 */
    private String approvalFlowCode;

    /** v2.0.0 数据权限 */
    private String ownerOrgCode;
    private String ownerDeptCode;

    private String createdAt;
    private String updatedAt;
}
