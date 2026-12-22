package com.target.ufs.product.dto.response.dashboard;

import lombok.Data;
import java.util.List;
import java.util.Map;

@Data
public class DashboardOverviewVO {
    private Map<String, String> kpis;
    private List<StatusItem> statusDistribution;
    private List<IssueTrend> issueTrend;
    private List<ExpireWarning> expireWarnings;
    private List<ActivityItem> recentActivities;
    private List<SalesRank> salesRank;

    @Data
    public static class StatusItem {
        private String status;
        private String label;
        private String count;
        private String ratio;
    }

    @Data
    public static class IssueTrend {
        private String month;
        private String label;
        private String count;
    }

    @Data
    public static class ExpireWarning {
        private String productId;
        private String productName;
        private String productCode;
        private String daysLeft;
        private String level;
        private String amount;
        private String customerCount;
    }

    @Data
    public static class ActivityItem {
        private String id;
        private String type;
        private String text;
        private String relativeTime;
        private String createdAt;
    }

    @Data
    public static class SalesRank {
        private String rank;
        private String productId;
        private String productName;
        private String salesAmount;
        private String customerCount;
        private String rate;
    }
}