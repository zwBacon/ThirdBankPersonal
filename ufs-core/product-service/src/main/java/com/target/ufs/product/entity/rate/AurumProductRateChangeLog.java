package com.target.ufs.product.entity.rate;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

@Data
@TableName("aurum_product_rate_change_log")
public class AurumProductRateChangeLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String productId;
    private String changeType;
    private String changeField;
    private String changeDesc;
    private String oldValue;
    private String newValue;
    private String approvalStatus;
    private String approvalInstanceId;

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