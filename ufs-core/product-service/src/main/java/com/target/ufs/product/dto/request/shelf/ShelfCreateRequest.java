package com.target.ufs.product.dto.request.shelf;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ShelfCreateRequest {

    @NotNull(message = "产品ID不能为空")
    private Long productId;

    @NotBlank(message = "上下架动作不能为空")
    private String actionType;

    private String unshelfReason;
    private String channels;
    private String effectiveDate;
    private String needApproval;
}