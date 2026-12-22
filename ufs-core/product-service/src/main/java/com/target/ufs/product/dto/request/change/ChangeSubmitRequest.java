package com.target.ufs.product.dto.request.change;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 文档 3.23.6 提交产品变更审批
 * id 走路径参数；flowId 走 body
 */
@Data
public class ChangeSubmitRequest {

    @NotNull(message = "审批流ID不能为空")
    private Long flowId;
}