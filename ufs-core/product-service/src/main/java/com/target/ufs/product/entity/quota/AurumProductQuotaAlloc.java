package com.target.ufs.product.entity.quota;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

@Data
@TableName("aurum_product_quota_alloc")
public class AurumProductQuotaAlloc {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String issueId;
    private String quotaId;
    private String allocType;
    private String allocTargetCode;
    private String allocTargetName;
    private String totalAmount;
    private String soldAmount;
    private String frozenAmount;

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