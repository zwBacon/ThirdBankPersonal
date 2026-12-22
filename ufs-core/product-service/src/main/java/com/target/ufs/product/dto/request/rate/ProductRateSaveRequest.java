package com.target.ufs.product.dto.request.rate;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import java.util.List;

@Data
public class ProductRateSaveRequest {
    @NotNull(message = "产品ID不能为空")
    private Long productId;
    private String rateType;
    private String baseRate;
    private String floatBase;
    private String floatValue;
    private String interestCalcMode;
    private String interestBaseDays;
    private List<TierItem> tiers;
    private List<StrategyItem> strategies;

    @Data
    public static class TierItem {
        private String termKey;
        private String amountKey;
        private String termLabel;
        private String amountMin;
        private String amountMax;
        private String rate;
        private String sortOrder;
    }

    @Data
    public static class StrategyItem {
        private String strategyCode;
        private String strategyName;
        private String strategyDesc;
        private String adjustType;
        private String adjustValue;
        private String enabledFlag;
    }
}