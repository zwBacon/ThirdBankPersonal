package com.target.ufs.product.dto.request.quota;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class QuotaSaveRequest {

    @NotNull(message = "发行批次ID不能为空")
    private Long issueId;

    @NotNull(message = "产品ID不能为空")
    private Long productId;

    @NotBlank(message = "总额度不能为空")
    private String totalAmount;

    private String warnThreshold;

    private List<AllocItem> allocs;

    @Data
    public static class AllocItem {
        private String allocType;
        private String allocTargetCode;
        private String allocTargetName;
        private String totalAmount;
    }
}