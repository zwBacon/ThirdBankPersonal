package com.target.ufs.product.entity.approval;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

@Data
@TableName("aurum_approval_instance")
public class AurumApprovalInstance {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String instanceCode;
    private String flowId;
    private String bizType;
    private String bizId;
    private String bizTitle;
    /** v2.1：统一关联产品（披露/费率/上架等非产品业务可空） */
    private String productId;
    /** 业务编码 BIZ-YYYYMMDD-xxx */
    private String bizCode;
    /** NORMAL / URGENT（复用字典 CHANGE_LEVEL） */
    private String urgency;
    /** RESEARCH_ADMISSION / PRE_ISSUANCE / PRE_ISSUANCE_CORRECTION / CHANGE */
    private String approvalType;
    private String status;
    private String submitterId;
    private String submitterName;
    private String submittedAt;
    private String completedAt;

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