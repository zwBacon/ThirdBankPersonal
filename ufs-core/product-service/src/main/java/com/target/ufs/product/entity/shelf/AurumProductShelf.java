package com.target.ufs.product.entity.shelf;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

@Data
@TableName("aurum_product_shelf")
public class AurumProductShelf {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String productId;
    private String productCode;
    private String productName;
    private String actionType;
    private String unshelfReason;
    private String channels;
    private String effectiveDate;
    private String needApproval;
    private String approvalStatus;
    private String approvalInstanceId;
    private String executeStatus;
    private String executedAt;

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