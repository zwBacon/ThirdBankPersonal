package com.target.ufs.product.entity.fee;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

@Data
@TableName("aurum_product_fee_waiver")
public class AurumProductFeeWaiver {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String productId;
    private String waiverCode;
    private String waiverName;
    private String waiverDesc;
    private String applyScope;
    private String discountRatio;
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