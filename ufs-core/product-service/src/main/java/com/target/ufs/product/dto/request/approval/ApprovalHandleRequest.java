package com.target.ufs.product.dto.request.approval;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ApprovalHandleRequest {

    @NotNull(message = "任务ID不能为空")
    private Long taskId;

    @NotBlank(message = "审批动作不能为空")
    private String action;

    private String approverId;
    private String approverName;
    private String approverRole;
    private String commentText;
}