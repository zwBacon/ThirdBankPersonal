package com.target.ufs.product.dto.request.approval;

import lombok.Data;

@Data
public class ApprovalNodeRequest {

    private Long id;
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
}
