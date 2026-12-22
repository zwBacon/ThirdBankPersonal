package com.target.ufs.product.entity.rate;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

@Data
@TableName("aurum_product_rate_config")
public class AurumProductRateConfig {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String productId;
    private String rateType;
    private String baseRate;
    private String floatBase;
    private String floatValue;
    private String interestCalcMode;
    private String interestBaseDays;
    private String assetYieldRate;
    private String approvalStatus;
    private String effectiveDate;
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