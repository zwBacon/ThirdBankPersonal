package com.target.ufs.product.dto.response.stat;

import lombok.Data;
import java.util.List;
import java.util.Map;

/** 文档 3.20.3 销售统计看板 */
@Data
public class SalesDashboardVO {
    private Map<String, String> kpis;
    private List<Trend> trend;
    private List<ChannelDist> channelDistribution;
    private List<ProductRank> productRank;

    @Data
    public static class Trend {
        private String period;
        private String label;
        private String salesAmount;
        private String salesCount;
    }

    @Data
    public static class ChannelDist {
        private String channelCode;
        private String channelName;
        private String salesAmount;
        private String ratio;
    }

    @Data
    public static class ProductRank {
        private String rank;
        private String productId;
        private String productName;
        private String salesAmount;
        private String ratio;
        private String salesCount;
    }
}