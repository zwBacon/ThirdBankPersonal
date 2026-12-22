package com.target.ufs.product.dto.response.stat;

import lombok.Data;
import java.util.List;
import java.util.Map;

/** 文档 3.21.2 收益统计看板 */
@Data
public class ProfitDashboardVO {
    private Map<String, String> kpis;
    private List<Comparison> comparison;
    private List<Trend> trend;

    @Data
    public static class Comparison {
        private String productId;
        private String productName;
        private String costRate;
        private String yieldRate;
        private String spreadRate;
        private String volume;
        private String trendType;
        private String trendValue;
    }

    @Data
    public static class Trend {
        private String month;
        private String avgSpreadRate;
    }
}