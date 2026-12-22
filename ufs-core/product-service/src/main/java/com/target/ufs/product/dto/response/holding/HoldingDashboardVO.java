package com.target.ufs.product.dto.response.holding;

import lombok.Data;
import java.util.List;
import java.util.Map;

/** 文档 3.22.2 客户持有看板 */
@Data
public class HoldingDashboardVO {
    private Map<String, String> kpis;
    private List<TypeDist> typeDistribution;
    private List<RangeDist> amountRangeDistribution;

    @Data
    public static class TypeDist {
        private String customerType;
        private String amount;
        private String count;
    }

    @Data
    public static class RangeDist {
        private String range;
        private String count;
    }
}