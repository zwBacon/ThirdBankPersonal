package com.target.ufs.product.entity.fee;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

@Data
@TableName("aurum_product_fee_item")
public class AurumProductFeeItem {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String productId;
    private String feeCategory;
    private String feeCode;
    private String feeName;
    private String feeDesc;
    private String feeMode;
    private String feeValue;
    private String enabledFlag;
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