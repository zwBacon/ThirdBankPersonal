package com.target.ufs.product.service.impl.stat;

import com.target.ufs.common.core.exception.BizException;
import com.target.ufs.product.common.enums.ErrorCodeEnum;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.product.common.ProductConstants;
import com.target.ufs.product.common.util.ProductDateRangeUtils;
import com.target.ufs.product.config.properties.ProductBizProperties;
import com.target.ufs.product.dto.request.stat.SalesStatSaveRequest;
import com.target.ufs.product.dto.response.stat.SalesDashboardVO;
import com.target.ufs.product.entity.stat.AurumSalesDailyStat;
import com.target.ufs.product.mapper.stat.AurumSalesDailyStatMapper;
import com.target.ufs.product.service.stat.SalesStatService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Service
@RequiredArgsConstructor
public class SalesStatServiceImpl implements SalesStatService {

    private final AurumSalesDailyStatMapper salesDailyStatMapper;
    private final ProductBizProperties bizProps;

    @Override
    public Page<AurumSalesDailyStat> page(Integer pageNum, Integer pageSize,
                                          String statDate, Long productId, String channelCode) {
        Page<AurumSalesDailyStat> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<AurumSalesDailyStat> w = new LambdaQueryWrapper<>();
        w.eq(StringUtils.hasText(statDate), AurumSalesDailyStat::getStatDate, statDate)
                .eq(productId != null, AurumSalesDailyStat::getProductId,
                        productId == null ? null : String.valueOf(productId))
                .eq(StringUtils.hasText(channelCode), AurumSalesDailyStat::getChannelCode, channelCode)
                .orderByDesc(AurumSalesDailyStat::getStatDate)
                .orderByDesc(AurumSalesDailyStat::getCreatedAt);
        return salesDailyStatMapper.selectPage(page, w);
    }

    @Override
    public SalesDashboardVO dashboard(String timeRange) {
        int months = resolveWindowMonths(timeRange);
        LocalDate startDate = LocalDate.now().minusMonths(months);
        String startStr = startDate.format(ProductDateRangeUtils.DATE);

        List<AurumSalesDailyStat> all = salesDailyStatMapper.selectList(new LambdaQueryWrapper<>());
        List<AurumSalesDailyStat> filtered = all.stream()
                .filter(s -> s.getStatDate() != null && s.getStatDate().compareTo(startStr) >= 0)
                .toList();

        BigDecimal totalAmount = BigDecimal.ZERO;
        int totalCount = 0, activeCustomers = 0, newCustomers = 0;
        for (AurumSalesDailyStat s : filtered) {
            totalAmount = totalAmount.add(safeDecimal(s.getSalesAmount()));
            totalCount += safeInt(s.getSalesCount());
            activeCustomers += safeInt(s.getCustomerCount());
            newCustomers += safeInt(s.getNewCustomerCount());
        }

        BigDecimal avgAmount = totalCount > 0
                ? totalAmount.divide(BigDecimal.valueOf(totalCount), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
        BigDecimal newRatio = activeCustomers > 0
                ? BigDecimal.valueOf(newCustomers)
                        .divide(BigDecimal.valueOf(activeCustomers), 4, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        Map<String, String> kpis = new LinkedHashMap<>();
        kpis.put("totalSalesAmount", totalAmount.setScale(2, RoundingMode.HALF_UP).toPlainString());
        kpis.put("totalSalesCount", String.valueOf(totalCount));
        kpis.put("avgAmount", avgAmount.toPlainString());
        kpis.put("activeCustomerCount", String.valueOf(activeCustomers));
        kpis.put("newCustomerRatio", newRatio.toPlainString());
        kpis.put("salesAmountChange", "0.0000");
        kpis.put("salesCountChange", "0.0000");

        Map<String, BigDecimal> monthAmount = new TreeMap<>();
        Map<String, Integer> monthCount = new TreeMap<>();
        for (AurumSalesDailyStat s : filtered) {
            String d = s.getStatDate();
            if (d == null || d.length() < 6) continue;
            String m = d.substring(0, 6);
            monthAmount.merge(m, safeDecimal(s.getSalesAmount()), BigDecimal::add);
            monthCount.merge(m, safeInt(s.getSalesCount()), Integer::sum);
        }
        List<SalesDashboardVO.Trend> trend = new ArrayList<>();
        monthAmount.forEach((m, amt) -> {
            SalesDashboardVO.Trend t = new SalesDashboardVO.Trend();
            t.setPeriod(m);
            // P1-6（批次 4 已修）：标签输出 "月" 而非 "?"
            t.setLabel(m.substring(4) + "月");
            t.setSalesAmount(amt.setScale(2, RoundingMode.HALF_UP).toPlainString());
            t.setSalesCount(String.valueOf(monthCount.getOrDefault(m, 0)));
            trend.add(t);
        });

        // 渠道分布
        Map<String, BigDecimal> chanAmount = new HashMap<>();
        for (AurumSalesDailyStat s : filtered) {
            if (s.getChannelCode() == null) continue;
            chanAmount.merge(s.getChannelCode(), safeDecimal(s.getSalesAmount()), BigDecimal::add);
        }
        List<SalesDashboardVO.ChannelDist> channelDist = new ArrayList<>();
        BigDecimal finalTotalAmount = totalAmount;
        chanAmount.forEach((code, amt) -> {
            SalesDashboardVO.ChannelDist d = new SalesDashboardVO.ChannelDist();
            d.setChannelCode(code);
            d.setChannelName(code);
            d.setSalesAmount(amt.setScale(2, RoundingMode.HALF_UP).toPlainString());
            d.setRatio(finalTotalAmount.signum() > 0
                    ? amt.divide(finalTotalAmount, 4, RoundingMode.HALF_UP).toPlainString()
                    : "0.0000");
            channelDist.add(d);
        });

        // 产品排行
        Map<String, BigDecimal> prodAmount = new HashMap<>();
        Map<String, Integer> prodCount = new HashMap<>();
        Map<String, String> prodName = new HashMap<>();
        for (AurumSalesDailyStat s : filtered) {
            if (s.getProductId() == null) continue;
            prodAmount.merge(s.getProductId(), safeDecimal(s.getSalesAmount()), BigDecimal::add);
            prodCount.merge(s.getProductId(), safeInt(s.getSalesCount()), Integer::sum);
            prodName.putIfAbsent(s.getProductId(), s.getProductName());
        }
        List<SalesDashboardVO.ProductRank> productRank = new ArrayList<>();
        List<Map.Entry<String, BigDecimal>> sorted = prodAmount.entrySet().stream()
                .sorted((a, b) -> b.getValue().compareTo(a.getValue()))
                .limit(bizProps.getSalesDashboardRankLimit())
                .toList();
        int idx = 1;
        for (Map.Entry<String, BigDecimal> e : sorted) {
            SalesDashboardVO.ProductRank r = new SalesDashboardVO.ProductRank();
            r.setRank(String.valueOf(idx++));
            r.setProductId(e.getKey());
            r.setProductName(prodName.get(e.getKey()));
            r.setSalesAmount(e.getValue().setScale(2, RoundingMode.HALF_UP).toPlainString());
            r.setRatio(totalAmount.signum() > 0
                    ? e.getValue().divide(totalAmount, 4, RoundingMode.HALF_UP).toPlainString()
                    : "0.0000");
            r.setSalesCount(String.valueOf(prodCount.getOrDefault(e.getKey(), 0)));
            productRank.add(r);
        }

        SalesDashboardVO vo = new SalesDashboardVO();
        vo.setKpis(kpis);
        vo.setTrend(trend);
        vo.setChannelDistribution(channelDist);
        vo.setProductRank(productRank);
        return vo;
    }

    @Override
    public Map<String, String> summary(String statDate, Long productId, String channelCode) {
        LambdaQueryWrapper<AurumSalesDailyStat> w = new LambdaQueryWrapper<>();
        w.eq(StringUtils.hasText(statDate), AurumSalesDailyStat::getStatDate, statDate)
                .eq(productId != null, AurumSalesDailyStat::getProductId,
                        productId == null ? null : String.valueOf(productId))
                .eq(StringUtils.hasText(channelCode), AurumSalesDailyStat::getChannelCode, channelCode);

        List<AurumSalesDailyStat> list = salesDailyStatMapper.selectList(w);

        BigDecimal totalSalesAmount = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        int totalSalesCount = 0, totalCustomerCount = 0, totalNewCustomerCount = 0;
        for (AurumSalesDailyStat stat : list) {
            totalSalesAmount = totalSalesAmount.add(parseAmount(stat.getSalesAmount()));
            totalSalesCount += parseInt(stat.getSalesCount());
            totalCustomerCount += parseInt(stat.getCustomerCount());
            totalNewCustomerCount += parseInt(stat.getNewCustomerCount());
        }

        Map<String, String> result = new LinkedHashMap<>();
        result.put("totalSalesAmount", totalSalesAmount.toPlainString());
        result.put("totalSalesCount", String.valueOf(totalSalesCount));
        result.put("totalCustomerCount", String.valueOf(totalCustomerCount));
        result.put("totalNewCustomerCount", String.valueOf(totalNewCustomerCount));
        return result;
    }

    /** 新增统计记录 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long save(SalesStatSaveRequest request, Long operatorId) {
        String now = ProductDateRangeUtils.nowStr();
        String opId = String.valueOf(operatorId);

        AurumSalesDailyStat stat = new AurumSalesDailyStat();
        stat.setStatDate(request.getStatDate());
        stat.setProductId(request.getProductId());
        stat.setProductCode(request.getProductCode());
        stat.setProductName(request.getProductName());
        stat.setChannelCode(request.getChannelCode());
        stat.setSalesAmount(defaultZero(request.getSalesAmount()));
        stat.setSalesCount(defaultZero(request.getSalesCount()));
        stat.setCustomerCount(defaultZero(request.getCustomerCount()));
        stat.setNewCustomerCount(defaultZero(request.getNewCustomerCount()));
        stat.setCreatedBy(opId);
        stat.setCreatedAt(now);
        stat.setDeletedFlag(ProductConstants.LOGIC_NOT_DELETED_STR);
        stat.setVersion(ProductConstants.INITIAL_VERSION);

        salesDailyStatMapper.insert(stat);
        return stat.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        AurumSalesDailyStat stat = salesDailyStatMapper.selectById(id);
        if (stat == null) {
            throw new BizException(ErrorCodeEnum.SALES_STAT_NOT_EXIST);
        }
        salesDailyStatMapper.deleteById(id);
    }

    // ==================== 私有工具 ====================

    private int resolveWindowMonths(String timeRange) {
        if (timeRange == null) return 1;
        return switch (timeRange) {
            case "week", "month" -> 1;
            case "quarter" -> 3;
            case "year" -> 12;
            default -> 1;
        };
    }

    /** 严格解析：非法数字抛异常（用于单条写入） */
    private BigDecimal parseAmount(String value) {
        if (!StringUtils.hasText(value)) return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        try {
            return new BigDecimal(value).setScale(2, RoundingMode.HALF_UP);
        } catch (NumberFormatException e) {
            throw new BizException(ErrorCodeEnum.SALES_AMOUNT_INVALID);
        }
    }

    /** 严格解析：非法整数抛异常 */
    private int parseInt(String value) {
        if (!StringUtils.hasText(value)) return 0;
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            throw new BizException(ErrorCodeEnum.SALES_COUNT_INVALID);
        }
    }

    private BigDecimal safeDecimal(String v) {
        if (!StringUtils.hasText(v)) return BigDecimal.ZERO;
        try {
            return new BigDecimal(v.trim());
        } catch (Exception e) {
            return BigDecimal.ZERO;
        }
    }

    private int safeInt(String v) {
        if (!StringUtils.hasText(v)) return 0;
        try {
            return Integer.parseInt(v.trim());
        } catch (Exception e) {
            return 0;
        }
    }

    private String defaultZero(String value) {
        return StringUtils.hasText(value) ? value : "0";
    }
}
