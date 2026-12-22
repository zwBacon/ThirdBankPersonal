package com.target.ufs.product.entity.renew;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

@Data
@TableName("aurum_product_renew_config")
public class AurumProductRenewConfig {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String productId;
    private String autoRenewFlag;
    private String renewTermValue;
    private String renewTermUnit;
    private String renewRateType;
    private String renewCustomRate;
    private String notifyBeforeDays;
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