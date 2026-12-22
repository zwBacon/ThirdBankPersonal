package com.target.ufs.product.dto.request.product;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;
import java.util.List;

@Data
public class BatchShelfRequest {
    @NotEmpty(message = "产品ID列表不能为空")
    private List<String> productIds;
    @NotBlank(message = "上下架动作不能为空")
    private String actionType;
    private String unshelfReason;
    private String channels;
    private String effectiveDate;
    /** "TRUE" / "FALSE" */
    private String needApproval;
}