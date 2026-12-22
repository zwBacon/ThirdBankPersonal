package com.target.ufs.product.entity.shelf;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

@Data
@TableName("aurum_product_shelf_log")
public class AurumProductShelfLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String productId;
    private String shelfId;
    private String productName;
    private String productCode;
    private String actionType;
    private String reason;
    private String channels;
    private String operatorId;
    private String operatorName;
    private String operatorRole;
    private String status;
    private String ipAddress;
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