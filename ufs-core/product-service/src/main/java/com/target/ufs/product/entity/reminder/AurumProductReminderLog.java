package com.target.ufs.product.entity.reminder;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

@Data
@TableName("aurum_product_reminder_log")
public class AurumProductReminderLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String ruleId;
    private String ruleName;
    private String channelCode;
    private String sentCount;
    private String successCount;
    private String sendStatus;
    private String sentAt;
    private String failDetail;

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