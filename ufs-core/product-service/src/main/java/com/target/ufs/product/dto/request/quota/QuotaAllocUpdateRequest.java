package com.target.ufs.product.dto.request.quota;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;
import java.util.List;

/** 文档 3.10.5 批量更新额度分配 */
@Data
public class QuotaAllocUpdateRequest {
    @NotEmpty(message = "分配明细不能为空")
    private List<AllocItem> allocs;

    @Data
    public static class AllocItem {
        private String allocType;
        private String allocTargetCode;
        private String allocTargetName;
        private String totalAmount;
    }
}