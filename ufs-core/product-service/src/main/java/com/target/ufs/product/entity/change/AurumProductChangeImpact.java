package com.target.ufs.product.entity.change;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

@Data
@TableName("aurum_product_change_impact")
public class AurumProductChangeImpact {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String changeId;
    private String affectedCustomers;
    private String affectedAmount;
    private String impactDesc;
    private String estimatedCompleteDate;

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