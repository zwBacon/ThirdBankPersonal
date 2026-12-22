package com.target.ufs.product.dto.request.product;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;
import java.util.List;

@Data
public class BatchDeleteRequest {
    @NotEmpty(message = "产品ID列表不能为空")
    private List<String> productIds;
}