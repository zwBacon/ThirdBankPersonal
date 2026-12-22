package com.target.ufs.product.entity.config;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;

/**
 * 附件规则配置（aurum_attachment_rule_config，60 行 = 6 类 × 10 项）。
 */
@Data
@TableName("aurum_attachment_rule_config")
public class AttachmentRuleConfig implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private String productType;
    /** DOC_SPEC / ATTACH_01 ~ ATTACH_09 */
    private String docType;
    /** TRUE / FALSE */
    private String requiredFlag;
    /** GENERATED / UPLOADED / GENERATED_REVIEWED */
    private String sourceMode;
    /** TRUE / FALSE */
    private String waiveAllowed;
    private String effectiveStart;
    private String effectiveEnd;
    /** ENABLED / DISABLED */
    private String status;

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
