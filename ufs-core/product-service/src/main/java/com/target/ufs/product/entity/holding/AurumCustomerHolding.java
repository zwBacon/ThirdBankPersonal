package com.target.ufs.product.entity.holding;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

@Data
@TableName("aurum_customer_holding")
public class AurumCustomerHolding {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String customerId;
    private String customerName;
    private String customerType;
    private String productId;
    private String productCode;
    private String productName;
    private String issueId;
    private String amount;
    private String ratio;
    private String startDate;
    private String expireDate;
    private String holdingStatus;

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