package com.target.ufs.product.entity.approval;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.util.List;

@Data
@TableName("aurum_approval_flow")
public class AurumApprovalFlow {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String flowCode;
    private String flowName;
    private String bizType;
    private String nodeConfig;
    private String enabledFlag;
    private String status;
    private Integer allowCc;
    private Integer allowSelfApprove;
    private String instanceTitleTemplate;
    private String description;

    @TableField(exist = false)
    private List<AurumApprovalNode> nodes;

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