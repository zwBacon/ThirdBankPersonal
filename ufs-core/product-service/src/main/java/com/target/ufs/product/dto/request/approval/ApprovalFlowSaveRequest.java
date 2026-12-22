package com.target.ufs.product.dto.request.approval;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class ApprovalFlowSaveRequest {

    @NotBlank(message = "审批流编码不能为空")
    private String flowCode;

    @NotBlank(message = "审批流名称不能为空")
    private String flowName;

    @NotBlank(message = "业务类型不能为空")
    private String bizType;

    private String status;
    private String enabledFlag;
    private Integer allowCc;
    private Integer allowSelfApprove;
    private String instanceTitleTemplate;
    private String description;
    private List<ApprovalNodeRequest> nodes = new ArrayList<>();
}
