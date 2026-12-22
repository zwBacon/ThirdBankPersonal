package com.target.ufs.product.entity.expire;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

@Data
@TableName("aurum_product_expire_record")
public class AurumProductExpireRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String productId;
    private String holdingId;
    private String customerId;
    private String expireDate;
    private String daysLeft;
    private String expireLevel;
    private String amount;
    private String customerCount;
    private String handledFlag;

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