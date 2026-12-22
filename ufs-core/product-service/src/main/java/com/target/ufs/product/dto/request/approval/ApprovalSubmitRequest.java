package com.target.ufs.product.dto.request.approval;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import java.util.Map;

/** 文档 3.26.5 统一提交审批 */
@Data
public class ApprovalSubmitRequest {
    @NotBlank(message = "业务类型不能为空")
    private String bizType;
    @NotNull(message = "业务ID不能为空")
    private Long bizId;
    @NotNull(message = "审批流ID不能为空")
    private Long flowId;
    private Map<String, Object> extraData;
}