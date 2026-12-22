package com.target.ufs.product.dto.response.approval;

import lombok.Data;

/**
 * 待办 / 审批中心任务视图（BACKEND_V2 §4.9）。
 */
@Data
public class ApprovalTaskVO {

    private String id;
    private String instanceId;
    private String instanceCode;
    private String instanceStatus;
    private String bizType;
    private String bizId;
    private String bizTitle;
    private String bizCode;
    private String approvalType;
    private String productId;
    private String productName;
    private String productCode;
    private String lifecycleStage;
    private String approvalStatus;
    private String urgency;
    private String nodeCode;
    private String nodeName;
    private String nodeOrder;
    private String approverId;
    private String approverName;
    private String approverRole;
    private String taskStatus;
    private String commentText;
    private String handledAt;
    private String submitterName;
    private String submitterId;
    private String submittedAt;
    private String completedAt;
    private String createdAt;
}
