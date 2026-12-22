package com.target.ufs.product.entity.renew;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

@Data
@TableName("aurum_product_renew_record")
public class AurumProductRenewRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String renewCode;
    private String productId;
    private String customerId;
    private String customerName;
    private String customerType;
    private String originalAmount;
    private String renewAmount;
    private String renewRate;
    private String renewType;
    private String renewDate;
    private String renewStatus;
    private String failReason;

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