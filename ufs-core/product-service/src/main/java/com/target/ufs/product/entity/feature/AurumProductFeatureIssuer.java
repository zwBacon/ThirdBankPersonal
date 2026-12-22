package com.target.ufs.product.entity.feature;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;

/**
 * 产品发行机构特性集（v2.0.0 新增，1:1 关联主表）。
 *
 * <p>来源：DATABASE_SPEC v1.0.2 §4 / SCHEMA_FULL.sql v1.0.2 阶段 3。</p>
 * <p>字段数：16（id + product_id + 8 业务 + 4 审计 + deleted_flag + version）。</p>
 * <p>索引：{@code uk_aurum_feature_issuer_product (product_id) WHERE deleted_flag='0'}。</p>
 */
@Data
@TableName("aurum_product_feature_issuer")
public class AurumProductFeatureIssuer implements Serializable {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 关联主表 aurum_product.id */
    private String productId;

    /* ==================== 8 业务字段 ==================== */
    private String issuerCreditCode;
    private String issuerFinCode;
    private String issuerNameCn;
    private String issuerNameEn;
    private String issuerLeiCode;
    private String issuerContactPhone;
    private String issuerWebUrl;
    private String issuerContactEmail;

    /* ==================== 审计字段 ==================== */
    @TableField(fill = FieldFill.INSERT)
    private String createdBy;

    @TableField(fill = FieldFill.INSERT)
    private String createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private String updatedBy;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private String updatedAt;

    @TableLogic(value = "0", delval = "1")
    private String deletedFlag;

    @Version
    @TableField(fill = FieldFill.INSERT)
    private Integer version;
}
