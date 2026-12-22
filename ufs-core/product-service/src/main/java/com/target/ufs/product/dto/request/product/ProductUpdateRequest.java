package com.target.ufs.product.dto.request.product;

import lombok.Data;

/**
 * 文档 3.1.5 修改产品。
 * <p>1-E 改造：{@code minAmount} 由 {@code BigDecimal} 改为 {@code String}。
 * null 表示不更新；非 null 时由 ServiceImpl 做数字/正数校验。</p>
 */
@Data
public class ProductUpdateRequest {
    private String productName;
    private String productShortName;
    private String productNameEn;
    private String productStatus;
    private String riskLevel;
    private String productTags;
    private String termType;
    private String termValue;
    private String termUnit;

    /** 起购金额（字符串，null 表示不更新） */
    private String minAmount;

    private String maxAmount;
    private String incrementAmount;
    private String rateType;
    private String baseRate;
    private String summary;
    private String detailText;
    private String slogan;
    private String salesRegion;
    private String customerSegment;

        /** 适用币种（仅 DRAFT 阶段可改；研发准入通过后锁定） */
    private String suitCurrency;

    /** v2.1 产品目录（仅允许启用叶子节点） */
    private String productCatalogId;

    /** 乐观锁版本号（前端传当前版本；null 则不做版本检查） */
    private Integer version;
}
