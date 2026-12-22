package com.target.ufs.product.entity.quota;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

@Data
@TableName("aurum_product_quota")
public class AurumProductQuota {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String issueId;
    private String productId;
    private String totalAmount;
    private String soldAmount;
    private String frozenAmount;
    private String warnThreshold;

    /* ==================== v2.2 额度唯一余额源（契约 §2.8） ==================== */
    /** 额度控制开关（TRUE/FALSE） */
    private String quotaControl;
    /** 可用额度 = total_amount - sold_amount - frozen_amount */
    private String availableAmount;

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