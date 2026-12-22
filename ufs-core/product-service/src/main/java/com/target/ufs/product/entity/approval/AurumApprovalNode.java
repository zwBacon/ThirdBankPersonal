package com.target.ufs.product.entity.approval;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("aurum_approval_node")
public class AurumApprovalNode {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long flowId;
    private String nodeCode;
    private String nodeName;
    private Long approverOrgId;
    private String approverOrgName;
    private Long approverDeptId;
    private String approverDeptName;
    private Long approverPositionId;
    private String approverPositionName;
    private Long approverUserId;
    private String approverUserName;
    private String rejectStrategy;
    private Long rejectTargetNodeId;
    private Integer allowCc;
    private String ccUserIds;
    private Integer timeoutHours;
    private String timeoutAction;
    private Long timeoutTargetUserId;
    private String autoPassRule;
    private Integer commentRequired;
    private String status;
    private Integer sortNo;
    private String description;
    private String createdBy;
    private String createdAt;
    private String updatedBy;
    private String updatedAt;
    private String deletedFlag;
    private Integer version;
}
