package com.target.ufs.product.entity.approval;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

@Data
@TableName("aurum_approval_task")
public class AurumApprovalTask {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String instanceId;
    private String nodeCode;
    private String nodeName;
    private String nodeOrder;
    private String approverId;
    private String approverName;
    private String approverRole;
    private String taskStatus;
    private String commentText;
    private String handledAt;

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