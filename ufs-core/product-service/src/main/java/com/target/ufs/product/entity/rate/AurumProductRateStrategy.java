package com.target.ufs.product.entity.rate;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

@Data
@TableName("aurum_product_rate_strategy")
public class AurumProductRateStrategy {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String productId;
    private String rateConfigId;
    private String strategyCode;
    private String strategyName;
    private String strategyDesc;
    private String adjustType;
    private String adjustValue;
    private String enabledFlag;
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