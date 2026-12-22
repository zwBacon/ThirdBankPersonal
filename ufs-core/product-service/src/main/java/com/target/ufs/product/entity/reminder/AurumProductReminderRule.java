package com.target.ufs.product.entity.reminder;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

@Data
@TableName("aurum_product_reminder_rule")
public class AurumProductReminderRule {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String ruleName;
    private String productScope;
    private String daysBefore;
    private String targetType;
    private String channels;
    private String freqType;
    private String contentTemplate;
    private String enabledFlag;
    private String lastSentAt;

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