package com.target.ufs.product.service.impl.dashboard;

import com.target.ufs.product.common.enums.ProductStatusEnum;
import com.target.ufs.product.common.enums.BoolStrEnum;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.target.ufs.product.dto.response.dashboard.DashboardOverviewVO;
import com.target.ufs.product.entity.audit.AurumAuditLog;
import com.target.ufs.product.entity.expire.AurumProductExpireRecord;
import com.target.ufs.product.entity.issue.AurumProductIssue;
import com.target.ufs.product.entity.product.AurumProduct;
import com.target.ufs.product.entity.stat.AurumSalesDailyStat;
import com.target.ufs.product.mapper.audit.AurumAuditLogMapper;
import com.target.ufs.product.mapper.expire.AurumProductExpireRecordMapper;
import com.target.ufs.product.mapper.issue.AurumProductIssueMapper;
import com.target.ufs.product.mapper.product.AurumProductMapper;
import com.target.ufs.product.mapper.stat.AurumSalesDailyStatMapper;
import com.target.ufs.product.service.dashboard.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
 import com.target.ufs.product.entity.feature.AurumProductFeatureDeposit;
 import com.target.ufs.product.mapper.feature.DepositFeatureMapper;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DashboardServiceImpl implements DashboardService {

    private final AurumProductMapper productMapper;
    private final AurumProductIssueMapper issueMapper;
    private final AurumProductExpireRecordMapper expireRecordMapper;
    private final AurumAuditLogMapper auditLogMapper;
    private final AurumSalesDailyStatMapper salesMapper;
    private final DepositFeatureMapper depositFeatureMapper;

    private static final String LABEL_ON_SALE = "在售";
    private static final String LABEL_PENDING_REVIEW = "待审核";
    private static final String LABEL_OFF_SHELF = "已下架";
    private static final String LABEL_DRAFT = "草稿";

    private static final Map<String, String> STATUS_LABELS = Map.of(
            ProductStatusEnum.ON_SALE.getCode(), LABEL_ON_SALE,
            ProductStatusEnum.PENDING_REVIEW.getCode(), LABEL_PENDING_REVIEW,
            ProductStatusEnum.OFF_SHELF.getCode(), LABEL_OFF_SHELF,
            ProductStatusEnum.DRAFT.getCode(), LABEL_DRAFT
    );

    @Override
    public DashboardOverviewVO overview(int trendMonths, int expireTopN, int activityTopN, int salesTopN) {
        DashboardOverviewVO vo = new DashboardOverviewVO();

        List<AurumProduct> products = productMapper.selectList(new LambdaQueryWrapper<>());
        long total = products.size();
        long onSale = products.stream().filter(p -> ProductStatusEnum.ON_SALE.getCode().equals(p.getProductStatus())).count();
        long pending = products.stream().filter(p -> ProductStatusEnum.PENDING_REVIEW.getCode().equals(p.getProductStatus())).count();

        // P2：硬编码 "yyyyMMdd" → ProductDateRangeUtils.todayStr()
        String todayPrefix = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        long todayNew = products.stream()
                .filter(p -> p.getCreatedAt() != null && p.getCreatedAt().startsWith(todayPrefix))
                .count();

        // 到期预警数量
        long expiringCount = expireRecordMapper.selectCount(
                new LambdaQueryWrapper<AurumProductExpireRecord>()
                        .eq(AurumProductExpireRecord::getHandledFlag, BoolStrEnum.FALSE.getCode()));

        // v2.0.0：平均执行利率从 feature_deposit.execRate 取（主表无 baseRate）
        List<AurumProductFeatureDeposit> deposits = depositFeatureMapper.selectList(new LambdaQueryWrapper<>());
        BigDecimal sumRate = BigDecimal.ZERO;
        long rateCount = 0L;
        for (AurumProductFeatureDeposit d : deposits) {
            BigDecimal r = safeDecimal(d.getExecRate());
            if (r.signum() > 0) {
                sumRate = sumRate.add(r);
                rateCount++;
            }
        }
        BigDecimal avgRate = rateCount > 0
                ? sumRate.divide(BigDecimal.valueOf(rateCount), 4, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
        Map<String, String> kpis = new LinkedHashMap<>();
        kpis.put("totalCount", String.valueOf(total));
        kpis.put("onSaleCount", String.valueOf(onSale));
        kpis.put("pendingCount", String.valueOf(pending));
        kpis.put("todayNewCount", String.valueOf(todayNew));
        kpis.put("expiringCount", String.valueOf(expiringCount));
        kpis.put("avgRate", avgRate.setScale(4, RoundingMode.HALF_UP).toPlainString());
        vo.setKpis(kpis);

        // 状态分布
        Map<String, Long> statusCounts = products.stream()
                .filter(p -> p.getProductStatus() != null)
                .collect(Collectors.groupingBy(AurumProduct::getProductStatus, Collectors.counting()));
        List<DashboardOverviewVO.StatusItem> statusList = new ArrayList<>();
        statusCounts.forEach((status, cnt) -> {
            DashboardOverviewVO.StatusItem item = new DashboardOverviewVO.StatusItem();
            item.setStatus(status);
            item.setLabel(STATUS_LABELS.getOrDefault(status, status));
            item.setCount(String.valueOf(cnt));
            item.setRatio(total > 0
                    ? BigDecimal.valueOf(cnt).divide(BigDecimal.valueOf(total), 4, RoundingMode.HALF_UP).toPlainString()
                    : "0.0000");
            statusList.add(item);
        });
        vo.setStatusDistribution(statusList);

        // 发行趋势
        List<AurumProductIssue> issues = issueMapper.selectList(new LambdaQueryWrapper<>());
        Map<String, Long> monthCounts = new TreeMap<>(Comparator.reverseOrder());
        for (AurumProductIssue issue : issues) {
            String d = issue.getRaiseStartDate();
            if (d != null && d.length() >= 6) {
                monthCounts.merge(d.substring(0, 6), 1L, Long::sum);
            }
        }
        List<DashboardOverviewVO.IssueTrend> trends = monthCounts.entrySet().stream()
                .limit(trendMonths)
                .map(e -> {
                    DashboardOverviewVO.IssueTrend t = new DashboardOverviewVO.IssueTrend();
                    t.setMonth(e.getKey());
                    t.setLabel(e.getKey().substring(4) + "月");
                    t.setCount(String.valueOf(e.getValue()));
                    return t;
                }).collect(Collectors.toList());
        vo.setIssueTrend(trends);

        // 到期预警明细
        List<AurumProductExpireRecord> warnings = expireRecordMapper.selectList(
                new LambdaQueryWrapper<AurumProductExpireRecord>()
                        .eq(AurumProductExpireRecord::getHandledFlag, BoolStrEnum.FALSE.getCode())
                        .orderByAsc(AurumProductExpireRecord::getExpireDate)
                        .last("LIMIT " + expireTopN));
        Map<String, AurumProduct> productMap = products.stream()
                .collect(Collectors.toMap(p -> String.valueOf(p.getId()), p -> p, (a, b) -> a));
        List<DashboardOverviewVO.ExpireWarning> warningList = new ArrayList<>();
        for (AurumProductExpireRecord r : warnings) {
            AurumProduct p = productMap.get(r.getProductId());
            DashboardOverviewVO.ExpireWarning w = new DashboardOverviewVO.ExpireWarning();
            w.setProductId(r.getProductId());
            w.setProductName(p == null ? null : p.getProductName());
            w.setProductCode(p == null ? null : p.getProductCode());
            w.setDaysLeft(r.getDaysLeft());
            w.setLevel(r.getExpireLevel());
            w.setAmount(r.getAmount());
            w.setCustomerCount(r.getCustomerCount());
            warningList.add(w);
        }
        vo.setExpireWarnings(warningList);

        // 最近动态
        List<AurumAuditLog> recent = auditLogMapper.selectList(
                new LambdaQueryWrapper<AurumAuditLog>()
                        .orderByDesc(AurumAuditLog::getCreatedAt)
                        .last("LIMIT " + activityTopN));
        List<DashboardOverviewVO.ActivityItem> activities = new ArrayList<>();
        for (AurumAuditLog log : recent) {
            DashboardOverviewVO.ActivityItem a = new DashboardOverviewVO.ActivityItem();
            a.setId(String.valueOf(log.getId()));
            a.setType(log.getOperationType());
            a.setText(log.getOperatorName() + " 执行了 " + log.getOperationType());
            a.setRelativeTime(relativeTime(log.getCreatedAt()));
            a.setCreatedAt(log.getCreatedAt());
            activities.add(a);
        }
        vo.setRecentActivities(activities);

        // 销售排行
        List<AurumSalesDailyStat> stats = salesMapper.selectList(new LambdaQueryWrapper<>());
        Map<String, BigDecimal> amountMap = new HashMap<>();
        Map<String, Integer> customerMap = new HashMap<>();
        Map<String, AurumSalesDailyStat> sampleMap = new HashMap<>();
        for (AurumSalesDailyStat s : stats) {
            if (s.getProductId() == null) continue;
            BigDecimal amt = safeDecimal(s.getSalesAmount());
            amountMap.merge(s.getProductId(), amt, BigDecimal::add);
            int cust = safeInt(s.getCustomerCount());
            customerMap.merge(s.getProductId(), cust, Integer::sum);
            sampleMap.putIfAbsent(s.getProductId(), s);
        }
        // P2：删除原 ranks() 冗余计算（结果随后被循环覆盖），直接按金额降序 + 限 TopN
        List<DashboardOverviewVO.SalesRank> ranks = amountMap.entrySet().stream()
                .sorted((a, b) -> b.getValue().compareTo(a.getValue()))
                .limit(salesTopN)
                .map(e -> {
                    DashboardOverviewVO.SalesRank r = new DashboardOverviewVO.SalesRank();
                    AurumSalesDailyStat sample = sampleMap.get(e.getKey());
                    r.setProductId(e.getKey());
                    r.setProductName(sample == null ? null : sample.getProductName());
                    r.setSalesAmount(e.getValue().setScale(2, RoundingMode.HALF_UP).toPlainString());
                    r.setCustomerCount(String.valueOf(customerMap.getOrDefault(e.getKey(), 0)));
                    return r;
                }).collect(Collectors.toList());
        // 设置 rank
        int idx = 1;
        for (DashboardOverviewVO.SalesRank r : ranks) r.setRank(String.valueOf(idx++));
        vo.setSalesRank(ranks);

        return vo;
    }

    private String relativeTime(String timeStr) {
        if (timeStr == null) return "";
        try {
            // 兼容 23 位 / 19 位
            String normalized = timeStr;
            if (timeStr.length() == 23) {
                normalized = timeStr.substring(0, 19) + "." + timeStr.substring(20);
            }
            LocalDateTime t = LocalDateTime.parse(normalized, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss[.SSS]"));
            long minutes = ChronoUnit.MINUTES.between(t, LocalDateTime.now());
            if (minutes < 1) return "刚刚";
            if (minutes < 60) return minutes + " 分钟前";
            long hours = minutes / 60;
            if (hours < 24) return hours + " 小时前";
            return (hours / 24) + " 天前";
        } catch (Exception e) {
            return "";
        }
    }

    private BigDecimal safeDecimal(String v) {
        if (v == null || v.isBlank()) return BigDecimal.ZERO;
        try { return new BigDecimal(v); } catch (Exception e) { return BigDecimal.ZERO; }
    }

    private int safeInt(String v) {
        if (v == null || v.isBlank()) return 0;
        try { return Integer.parseInt(v); } catch (Exception e) { return 0; }
    }
}
