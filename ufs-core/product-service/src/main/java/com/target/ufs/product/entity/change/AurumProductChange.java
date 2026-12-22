package com.target.ufs.product.entity.change;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

@Data
@TableName("aurum_product_change")
public class AurumProductChange {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String changeCode;
    private String productId;
    private String productName;
    private String productCode;
    private String changeType;
    private String changeLevel;
    private String changeField;
    private String oldValue;
    private String newValue;
    private String reason;
    private String status;
    private String applyStatus;
    private String approvalInstanceId;

    /* ==================== v2.2 变更/更正（契约 §2.4） ==================== */
    /** 更正类型（仅 CORRECTION 使用） */
    private String correctionType;
    /** 变更后新参数版本 */
    private String newParamVersionId;
    /** 变更字段 JSON */
    private String changedFieldsJson;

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