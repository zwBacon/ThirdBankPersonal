package com.target.ufs.product.service.impl.holding;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.product.entity.holding.AurumCustomerHolding;
import com.target.ufs.product.mapper.holding.AurumCustomerHoldingMapper;
import com.target.ufs.product.service.holding.CustomerHoldingService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class CustomerHoldingServiceImpl implements CustomerHoldingService {

    private final AurumCustomerHoldingMapper customerHoldingMapper;

    @Override
    public Page<AurumCustomerHolding> page(Integer pageNum,
                                           Integer pageSize,
                                           Long customerId,
                                           Long productId,
                                           String holdingStatus,
                                           String expireDateStart,
                                           String expireDateEnd) {

        Page<AurumCustomerHolding> page = new Page<>(pageNum, pageSize);

        LambdaQueryWrapper<AurumCustomerHolding> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(customerId != null, AurumCustomerHolding::getCustomerId,
                        customerId == null ? null : String.valueOf(customerId))
                .eq(productId != null, AurumCustomerHolding::getProductId,
                        productId == null ? null : String.valueOf(productId))
                .eq(StringUtils.hasText(holdingStatus), AurumCustomerHolding::getHoldingStatus, holdingStatus)
                .ge(StringUtils.hasText(expireDateStart), AurumCustomerHolding::getExpireDate, expireDateStart)
                .le(StringUtils.hasText(expireDateEnd), AurumCustomerHolding::getExpireDate, expireDateEnd)
                .orderByAsc(AurumCustomerHolding::getExpireDate)
                .orderByDesc(AurumCustomerHolding::getCreatedAt);

        return customerHoldingMapper.selectPage(page, wrapper);
    }

        // ============ 文档 3.22.2 客户持有看板 ============
    @Override
    public com.target.ufs.product.dto.response.holding.HoldingDashboardVO dashboard(Long productId) {
        LambdaQueryWrapper<AurumCustomerHolding> w = new LambdaQueryWrapper<>();
        w.eq(productId != null, AurumCustomerHolding::getProductId,
                productId == null ? null : String.valueOf(productId));
        java.util.List<AurumCustomerHolding> all = customerHoldingMapper.selectList(w);

        java.math.BigDecimal totalAmount = java.math.BigDecimal.ZERO;
        long totalCustomers = all.size();
        long expiring = 0;
        java.time.LocalDate today = java.time.LocalDate.now();
        java.time.LocalDate plus30 = today.plusDays(30);

        java.util.Map<String, java.math.BigDecimal> typeAmount = new java.util.HashMap<>();
        java.util.Map<String, Long> typeCount = new java.util.HashMap<>();
        long r1 = 0, r2 = 0, r3 = 0, r4 = 0, r5 = 0;

        for (AurumCustomerHolding h : all) {
            java.math.BigDecimal amt = safeDecimal(h.getAmount());
            totalAmount = totalAmount.add(amt);

            String type = h.getCustomerType() == null ? "UNKNOWN" : h.getCustomerType();
            typeAmount.merge(type, amt, java.math.BigDecimal::add);
            typeCount.merge(type, 1L, Long::sum);

            if (h.getExpireDate() != null) {
                try {
                    java.time.LocalDate exp = java.time.LocalDate.parse(h.getExpireDate(), com.target.ufs.product.common.util.ProductDateRangeUtils.DATE);
                    if (!exp.isAfter(plus30) && !exp.isBefore(today)) expiring++;
                } catch (Exception ignored) {}
            }

            if (amt.compareTo(new java.math.BigDecimal("100000")) < 0) r1++;
            else if (amt.compareTo(new java.math.BigDecimal("500000")) < 0) r2++;
            else if (amt.compareTo(new java.math.BigDecimal("1000000")) < 0) r3++;
            else if (amt.compareTo(new java.math.BigDecimal("5000000")) < 0) r4++;
            else r5++;
        }

        java.math.BigDecimal avgAmount = totalCustomers > 0
                ? totalAmount.divide(java.math.BigDecimal.valueOf(totalCustomers), 2, java.math.RoundingMode.HALF_UP)
                : java.math.BigDecimal.ZERO;

        java.util.Map<String, String> kpis = new java.util.LinkedHashMap<>();
        kpis.put("totalCustomerCount", String.valueOf(totalCustomers));
        kpis.put("totalAmount", totalAmount.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString());
        kpis.put("avgHoldingAmount", avgAmount.toPlainString());
        kpis.put("expiringCustomerCount", String.valueOf(expiring));

        java.util.List<com.target.ufs.product.dto.response.holding.HoldingDashboardVO.TypeDist> typeDist = new java.util.ArrayList<>();
        typeAmount.forEach((type, amt) -> {
            com.target.ufs.product.dto.response.holding.HoldingDashboardVO.TypeDist t = new com.target.ufs.product.dto.response.holding.HoldingDashboardVO.TypeDist();
            t.setCustomerType(type);
            t.setAmount(amt.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString());
            t.setCount(String.valueOf(typeCount.getOrDefault(type, 0L)));
            typeDist.add(t);
        });

        java.util.List<com.target.ufs.product.dto.response.holding.HoldingDashboardVO.RangeDist> ranges = new java.util.ArrayList<>();
        addRange(ranges, "<10万", r1);
        addRange(ranges, "10-50万", r2);
        addRange(ranges, "50-100万", r3);
        addRange(ranges, "100-500万", r4);
        addRange(ranges, "500万+", r5);

        com.target.ufs.product.dto.response.holding.HoldingDashboardVO vo = new com.target.ufs.product.dto.response.holding.HoldingDashboardVO();
        vo.setKpis(kpis);
        vo.setTypeDistribution(typeDist);
        vo.setAmountRangeDistribution(ranges);
        return vo;
    }

    private void addRange(java.util.List<com.target.ufs.product.dto.response.holding.HoldingDashboardVO.RangeDist> list,
                          String range, long count) {
        com.target.ufs.product.dto.response.holding.HoldingDashboardVO.RangeDist r = new com.target.ufs.product.dto.response.holding.HoldingDashboardVO.RangeDist();
        r.setRange(range);
        r.setCount(String.valueOf(count));
        list.add(r);
    }

    private java.math.BigDecimal safeDecimal(String v) {
        if (v == null || v.isBlank()) return java.math.BigDecimal.ZERO;
        try { return new java.math.BigDecimal(v); } catch (Exception e) { return java.math.BigDecimal.ZERO; }
    }
}