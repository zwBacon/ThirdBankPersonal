package com.target.ufs.product.service.impl.stat;

import com.target.ufs.product.common.enums.ErrorCodeEnum;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.product.common.ProductConstants;
import com.target.ufs.product.common.util.ProductDateRangeUtils;
import com.target.ufs.product.dto.request.stat.ProfitStatSaveRequest;
import com.target.ufs.product.dto.response.stat.ProfitDashboardVO;
import com.target.ufs.product.entity.stat.AurumProfitStat;
import com.target.ufs.product.mapper.stat.AurumProfitStatMapper;
import com.target.ufs.product.service.stat.ProfitStatService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import com.target.ufs.common.core.exception.BizException;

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
public class ProfitStatServiceImpl implements ProfitStatService {

    private final AurumProfitStatMapper profitStatMapper;

    @Override
    public Page<AurumProfitStat> page(Integer pageNum, Integer pageSize, String statDate, Long productId) {
        Page<AurumProfitStat> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<AurumProfitStat> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(StringUtils.hasText(statDate), AurumProfitStat::getStatDate, statDate)
                .eq(productId != null, AurumProfitStat::getProductId,
                        productId == null ? null : String.valueOf(productId))
                .orderByDesc(AurumProfitStat::getStatDate)
                .orderByDesc(AurumProfitStat::getCreatedAt);
        return profitStatMapper.selectPage(page, wrapper);
    }

    @Override
    public ProfitDashboardVO dashboard(String timeRange) {
        int months = switch (timeRange == null ? "month" : timeRange) {
            case "week" -> 1;
            case "month" -> 1;
            case "quarter" -> 3;
            case "year" -> 12;
            default -> 1;
        };
        LocalDate start = LocalDate.now().minusMonths(months);
        String startStr = start.format(ProductDateRangeUtils.DATE);

        List<AurumProfitStat> all = profitStatMapper.selectList(new LambdaQueryWrapper<>());
        List<AurumProfitStat> filtered = all.stream()
                .filter(s -> s.getStatDate() != null && s.getStatDate().compareTo(startStr) >= 0)
                .toList();

        BigDecimal sumCost = BigDecimal.ZERO, sumYield = BigDecimal.ZERO;
        BigDecimal sumVolume = BigDecimal.ZERO, sumProfit = BigDecimal.ZERO;
        int n = 0;
        for (AurumProfitStat s : filtered) {
            if (s.getCostRate() != null) { try { sumCost = sumCost.add(new BigDecimal(s.getCostRate())); n++; } catch (Exception ignored) {} }
            if (s.getYieldRate() != null) { try { sumYield = sumYield.add(new BigDecimal(s.getYieldRate())); } catch (Exception ignored) {} }
            if (s.getVolume() != null) { try { sumVolume = sumVolume.add(new BigDecimal(s.getVolume())); } catch (Exception ignored) {} }
            if (s.getProfitAmount() != null) { try { sumProfit = sumProfit.add(new BigDecimal(s.getProfitAmount())); } catch (Exception ignored) {} }
        }

        BigDecimal avgCost = n > 0 ? sumCost.divide(BigDecimal.valueOf(n), 4, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        BigDecimal avgYield = n > 0 ? sumYield.divide(BigDecimal.valueOf(n), 4, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        BigDecimal avgSpread = avgYield.subtract(avgCost);

        Map<String, String> kpis = new LinkedHashMap<>();
        kpis.put("avgCostRate", avgCost.toPlainString());
        kpis.put("avgYieldRate", avgYield.toPlainString());
        kpis.put("avgSpreadRate", avgSpread.toPlainString());
        kpis.put("totalVolume", sumVolume.setScale(2, RoundingMode.HALF_UP).toPlainString());
        kpis.put("totalProfit", sumProfit.setScale(2, RoundingMode.HALF_UP).toPlainString());

        Map<String, AurumProfitStat> latestByProduct = new HashMap<>();
        for (AurumProfitStat s : filtered) {
            latestByProduct.merge(s.getProductId(), s,
                    (a, b) -> (a.getStatDate() == null || b.getStatDate() == null) ? b
                            : (a.getStatDate().compareTo(b.getStatDate()) >= 0 ? a : b));
        }
        List<ProfitDashboardVO.Comparison> comps = new ArrayList<>();
        latestByProduct.values().forEach(s -> {
            ProfitDashboardVO.Comparison c = new ProfitDashboardVO.Comparison();
            c.setProductId(s.getProductId());
            c.setProductName(s.getProductName());
            c.setCostRate(s.getCostRate());
            c.setYieldRate(s.getYieldRate());
            c.setSpreadRate(s.getSpreadRate());
            c.setVolume(s.getVolume());
            c.setTrendType(s.getTrendType());
            c.setTrendValue(s.getTrendValue());
            comps.add(c);
        });

        Map<String, List<BigDecimal>> byMonth = new TreeMap<>();
        for (AurumProfitStat s : filtered) {
            String d = s.getStatDate();
            if (d == null || d.length() < 6) continue;
            String m = d.substring(0, 6);
            if (s.getSpreadRate() != null) {
                try { byMonth.computeIfAbsent(m, k -> new ArrayList<>()).add(new BigDecimal(s.getSpreadRate())); } catch (Exception ignored) {}
            }
        }
        List<ProfitDashboardVO.Trend> trend = new ArrayList<>();
        byMonth.forEach((m, list) -> {
            BigDecimal avg = list.stream().reduce(BigDecimal.ZERO, BigDecimal::add)
                    .divide(BigDecimal.valueOf(list.size()), 4, RoundingMode.HALF_UP);
            ProfitDashboardVO.Trend t = new ProfitDashboardVO.Trend();
            t.setMonth(m);
            t.setAvgSpreadRate(avg.toPlainString());
            trend.add(t);
        });

        ProfitDashboardVO vo = new ProfitDashboardVO();
        vo.setKpis(kpis);
        vo.setComparison(comps);
        vo.setTrend(trend);
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long save(ProfitStatSaveRequest request, Long operatorId) {
        String now = ProductDateRangeUtils.nowStr();
        String opId = String.valueOf(operatorId);

        AurumProfitStat stat = new AurumProfitStat();
        stat.setStatDate(request.getStatDate());
        stat.setProductId(request.getProductId());
        stat.setProductCode(request.getProductCode());
        stat.setProductName(request.getProductName());
        stat.setCostRate(request.getCostRate());
        stat.setYieldRate(request.getYieldRate());
        stat.setSpreadRate(request.getSpreadRate());
        stat.setVolume(request.getVolume());
        stat.setProfitAmount(request.getProfitAmount());
        stat.setTrendType(request.getTrendType());
        stat.setTrendValue(request.getTrendValue());
        stat.setCreatedBy(opId);
        stat.setCreatedAt(now);
        stat.setDeletedFlag(ProductConstants.LOGIC_NOT_DELETED_STR);
        stat.setVersion(ProductConstants.INITIAL_VERSION);
        profitStatMapper.insert(stat);
        return stat.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        AurumProfitStat stat = profitStatMapper.selectById(id);
        if (stat == null) throw new BizException(ErrorCodeEnum.PROFIT_STAT_NOT_EXIST);
        profitStatMapper.deleteById(id);
    }
}
