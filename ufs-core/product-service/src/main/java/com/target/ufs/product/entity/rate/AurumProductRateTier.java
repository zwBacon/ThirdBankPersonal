package com.target.ufs.product.entity.rate;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

@Data
@TableName("aurum_product_rate_tier")
public class AurumProductRateTier {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String productId;
    private String rateConfigId;
    private String termKey;
    private String amountKey;
    private String termLabel;
    private String amountMin;
    private String amountMax;
    private String rate;
    private String sortOrder;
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