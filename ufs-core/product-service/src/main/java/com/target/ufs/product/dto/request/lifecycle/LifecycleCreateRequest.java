package com.target.ufs.product.dto.request.lifecycle;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class LifecycleCreateRequest {

    @NotNull(message = "产品ID不能为空")
    private Long productId;

    @NotBlank(message = "节点状态不能为空")
    private String nodeStatus;

    private String actionName;
    private String remark;
    private String sortOrder;
}