package com.target.ufs.product.dto.request.fee;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class ProductFeeSaveRequest {

    @NotNull(message = "产品ID不能为空")
    private Long productId;

    private List<FeeItem> items;
    private List<WaiverItem> waivers;
    private CapItem cap;

    @Data
    public static class FeeItem {
        private String feeCategory;
        private String feeCode;
        private String feeName;
        private String feeDesc;
        private String feeMode;
        private String feeValue;
        private String enabledFlag;
        private String effectiveDate;
    }

    @Data
    public static class WaiverItem {
        private String waiverCode;
        private String waiverName;
        private String waiverDesc;
        private String applyScope;
        private String discountRatio;
        private String enabledFlag;
    }

    @Data
    public static class CapItem {
        private String singleMax;
        private String singleMaxEnabled;
        private String yearMax;
        private String yearMaxEnabled;
        private String customerMax;
        private String customerMaxEnabled;
    }
}