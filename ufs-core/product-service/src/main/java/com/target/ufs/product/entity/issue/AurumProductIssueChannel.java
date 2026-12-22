package com.target.ufs.product.entity.issue;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

@Data
@TableName("aurum_product_issue_channel")
public class AurumProductIssueChannel {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String issueId;
    private String channelCode;
    private String channelName;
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