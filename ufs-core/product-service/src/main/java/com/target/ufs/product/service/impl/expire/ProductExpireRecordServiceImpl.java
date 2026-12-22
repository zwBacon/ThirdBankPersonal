package com.target.ufs.product.service.impl.expire;

import com.target.ufs.common.core.exception.BizException;
import com.target.ufs.product.common.enums.BoolStrEnum;
import com.target.ufs.product.common.enums.CustomerTypeEnum;
import com.target.ufs.product.common.enums.ErrorCodeEnum;
import com.target.ufs.product.common.enums.ExpireLevelEnum;
import com.target.ufs.product.common.enums.HoldingStatusEnum;
import com.target.ufs.product.common.enums.RenewStatusEnum;
import com.target.ufs.product.common.enums.RenewTypeEnum;
import com.target.ufs.product.common.enums.SendStatusEnum;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.product.common.ProductConstants;
import com.target.ufs.product.common.util.ProductDateRangeUtils;
import com.target.ufs.product.config.properties.ProductBizProperties;
import com.target.ufs.product.dto.request.expire.ExpireRemindRequest;
import com.target.ufs.product.dto.request.expire.ExpireRenewRequest;
import com.target.ufs.product.dto.response.expire.ExpireCalendarVO;
import com.target.ufs.product.dto.response.expire.ExpireSummaryVO;
import com.target.ufs.product.entity.expire.AurumProductExpireRecord;
import com.target.ufs.product.entity.holding.AurumCustomerHolding;
import com.target.ufs.product.entity.product.AurumProduct;
import com.target.ufs.product.entity.reminder.AurumProductReminderLog;
import com.target.ufs.product.entity.renew.AurumProductRenewRecord;
import com.target.ufs.product.mapper.expire.AurumProductExpireRecordMapper;
import com.target.ufs.product.mapper.holding.AurumCustomerHoldingMapper;
import com.target.ufs.product.mapper.product.AurumProductMapper;
import com.target.ufs.product.mapper.reminder.AurumProductReminderLogMapper;
import com.target.ufs.product.mapper.renew.AurumProductRenewRecordMapper;
import com.target.ufs.product.service.expire.ProductExpireRecordService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ProductExpireRecordServiceImpl implements ProductExpireRecordService {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final AurumProductExpireRecordMapper expireRecordMapper;
    private final AurumCustomerHoldingMapper customerHoldingMapper;
    private final AurumProductMapper productMapper;
    private final AurumProductReminderLogMapper reminderLogMapper;
    private final AurumProductRenewRecordMapper renewRecordMapper;
    private final ProductBizProperties bizProps;

    @Override
    public Page<AurumProductExpireRecord> page(Integer pageNum, Integer pageSize,
                                               Long productId, String expireLevel, String handledFlag,
                                               String expireDateStart, String expireDateEnd,
                                               Integer minDaysLeft, Integer maxDaysLeft, String keyword) {
        Page<AurumProductExpireRecord> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<AurumProductExpireRecord> w = new LambdaQueryWrapper<>();
        w.eq(productId != null, AurumProductExpireRecord::getProductId,
                        productId == null ? null : String.valueOf(productId))
                .eq(StringUtils.hasText(expireLevel), AurumProductExpireRecord::getExpireLevel, expireLevel)
                .eq(StringUtils.hasText(handledFlag), AurumProductExpireRecord::getHandledFlag, handledFlag)
                .ge(StringUtils.hasText(expireDateStart), AurumProductExpireRecord::getExpireDate, expireDateStart)
                .le(StringUtils.hasText(expireDateEnd), AurumProductExpireRecord::getExpireDate, expireDateEnd)
                .apply(minDaysLeft != null, "CAST(days_left AS INTEGER) >= {0}", minDaysLeft)
                .apply(maxDaysLeft != null, "CAST(days_left AS INTEGER) <= {0}", maxDaysLeft)
                .like(StringUtils.hasText(keyword), AurumProductExpireRecord::getCustomerId, keyword)
                .orderByAsc(AurumProductExpireRecord::getExpireDate)
                .orderByDesc(AurumProductExpireRecord::getCreatedAt);
        return expireRecordMapper.selectPage(page, w);
    }

    // ============ 文档 3.15.2 到期预警汇总 ============
    @Override
    public ExpireSummaryVO summary(Long productId) {
        LambdaQueryWrapper<AurumProductExpireRecord> base = new LambdaQueryWrapper<>();
        base.eq(productId != null, AurumProductExpireRecord::getProductId,
                productId == null ? null : String.valueOf(productId));

        List<AurumProductExpireRecord> all = expireRecordMapper.selectList(base);

        BigDecimal totalAmount = BigDecimal.ZERO;
        long d7 = 0, d15 = 0, d30 = 0, urgent = 0, totalCustomers = 0;
        for (AurumProductExpireRecord r : all) {
            int days = safeInt(r.getDaysLeft());
            // 注意：d7/d15/d30 为前端 3.15.2 约定的展示粒度（7/15/30 天），非配置阈值，保留硬编码
            if (days <= 7) d7++;
            if (days <= 15) d15++;
            if (days <= 30) d30++;
            if (ExpireLevelEnum.URGENT.getCode().equals(r.getExpireLevel())) urgent++;
            try {
                totalAmount = totalAmount.add(new BigDecimal(r.getAmount() == null ? "0" : r.getAmount()));
            } catch (Exception ignored) {}
            totalCustomers += safeInt(r.getCustomerCount());
        }

        ExpireSummaryVO vo = new ExpireSummaryVO();
        vo.setD7Count(String.valueOf(d7));
        vo.setD15Count(String.valueOf(d15));
        vo.setD30Count(String.valueOf(d30));
        vo.setTotalAmount(totalAmount.setScale(2, RoundingMode.HALF_UP).toPlainString());
        vo.setTotalCustomers(String.valueOf(totalCustomers));
        vo.setUrgentCount(String.valueOf(urgent));
        return vo;
    }

    // ============ 文档 3.15.3 到期日历 ============
    @Override
    public ExpireCalendarVO calendar(Integer year, Integer month, Long productId) {
        if (year == null || month == null || month < 1 || month > 12) {
            throw new BizException(ErrorCodeEnum.EXPIRE_CALENDAR_PARAM_INVALID);
        }
        String prefix = String.format("%04d%02d", year, month);

        LambdaQueryWrapper<AurumProductExpireRecord> w = new LambdaQueryWrapper<>();
        w.likeRight(AurumProductExpireRecord::getExpireDate, prefix)
                .eq(productId != null, AurumProductExpireRecord::getProductId,
                        productId == null ? null : String.valueOf(productId));
        List<AurumProductExpireRecord> records = expireRecordMapper.selectList(w);

        Map<String, List<AurumProductExpireRecord>> dayMap = new TreeMap<>();
        for (AurumProductExpireRecord r : records) {
            dayMap.computeIfAbsent(r.getExpireDate(), k -> new ArrayList<>()).add(r);
        }

        Map<String, String> productNameCache = new HashMap<>();

        List<ExpireCalendarVO.Day> days = new ArrayList<>();
        dayMap.forEach((date, list) -> {
            BigDecimal total = BigDecimal.ZERO;
            Set<String> names = new LinkedHashSet<>();
            String maxLevel = ExpireLevelEnum.NORMAL.getCode();
            for (AurumProductExpireRecord r : list) {
                try { total = total.add(new BigDecimal(r.getAmount() == null ? "0" : r.getAmount())); } catch (Exception ignored) {}
                if (ExpireLevelEnum.URGENT.getCode().equals(r.getExpireLevel())) maxLevel = ExpireLevelEnum.URGENT.getCode();
                else if (ExpireLevelEnum.IMPORTANT.getCode().equals(r.getExpireLevel()) && !ExpireLevelEnum.URGENT.getCode().equals(maxLevel)) maxLevel = ExpireLevelEnum.IMPORTANT.getCode();

                String pid = r.getProductId();
                String pname = productNameCache.computeIfAbsent(pid, id -> {
                    AurumProduct p = productMapper.selectById(Long.valueOf(id));
                    return p == null ? null : p.getProductName();
                });
                if (pname != null) names.add(pname);
            }
            ExpireCalendarVO.Day d = new ExpireCalendarVO.Day();
            d.setDate(date);
            d.setCount(String.valueOf(list.size()));
            d.setAmount(total.setScale(2, RoundingMode.HALF_UP).toPlainString());
            d.setMaxLevel(maxLevel);
            d.setProductNames(new ArrayList<>(names));
            days.add(d);
        });

        ExpireCalendarVO vo = new ExpireCalendarVO();
        vo.setYear(String.valueOf(year));
        vo.setMonth(String.valueOf(month));
        vo.setDays(days);
        return vo;
    }

    // ============ 文档 3.15.7 提醒客户 ============
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> remind(Long id, ExpireRemindRequest request, Long operatorId) {
        AurumProductExpireRecord record = expireRecordMapper.selectById(id);
        if (record == null) throw new BizException(ErrorCodeEnum.EXPIRE_RECORD_NOT_EXIST);
        if (request == null || !StringUtils.hasText(request.getChannels())) {
            throw new BizException(ErrorCodeEnum.EXPIRE_REMIND_CHANNEL_EMPTY);
        }

        int sentCount = safeInt(record.getCustomerCount());
        int successCount = sentCount; // 简化：真实场景接短信/APP 网关

        // 记录提醒日志
        AurumProductReminderLog log = new AurumProductReminderLog();
        log.setRuleId("EXP-" + id);
        log.setRuleName("到期手动提醒");
        log.setChannelCode(request.getChannels());
        log.setSentCount(String.valueOf(sentCount));
        log.setSuccessCount(String.valueOf(successCount));
        log.setSendStatus(SendStatusEnum.SUCCESS.getCode());
        log.setSentAt(ProductDateRangeUtils.nowStr());
        log.setCreatedBy(String.valueOf(operatorId));
        log.setCreatedAt(ProductDateRangeUtils.nowStr());
        log.setDeletedFlag(ProductConstants.LOGIC_NOT_DELETED_STR);
        log.setVersion(ProductConstants.INITIAL_VERSION);
        reminderLogMapper.insert(log);

        Map<String, Object> result = new LinkedHashMap<>();
        // v2.1：data 仅需 sentCount / successCount（success 由响应体顶层承载）
        result.put("sentCount", String.valueOf(sentCount));
        result.put("successCount", String.valueOf(successCount));
        return result;
    }

    // ============ 文档 3.15.8 到期发起续作 ============
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long renew(Long id, ExpireRenewRequest request, Long operatorId) {
        AurumProductExpireRecord record = expireRecordMapper.selectById(id);
        if (record == null) throw new BizException(ErrorCodeEnum.EXPIRE_RECORD_NOT_EXIST);
        if (BoolStrEnum.TRUE.getCode().equals(record.getHandledFlag())) throw new BizException(ErrorCodeEnum.EXPIRE_RECORD_HANDLED);

        AurumProductRenewRecord renew = new AurumProductRenewRecord();
        renew.setRenewCode("RN-" + UUID.randomUUID().toString().replace("-", ""));
        renew.setProductId(record.getProductId());
        renew.setCustomerId(record.getCustomerId());
        renew.setCustomerName(null);
        renew.setCustomerType(CustomerTypeEnum.INDIVIDUAL.getCode());
        renew.setOriginalAmount(record.getAmount());
        renew.setRenewAmount(StringUtils.hasText(request.getRenewAmount()) ? request.getRenewAmount() : record.getAmount());
        renew.setRenewRate(request.getRenewRate());
        renew.setRenewType(StringUtils.hasText(request.getRenewType())
                ? request.getRenewType() : RenewTypeEnum.MANUAL.getCode());
        renew.setRenewDate(ProductDateRangeUtils.todayStr());
        renew.setRenewStatus(RenewStatusEnum.SUCCESS.getCode());
        renew.setCreatedBy(String.valueOf(operatorId));
        renew.setCreatedAt(ProductDateRangeUtils.nowStr());
        renew.setDeletedFlag(ProductConstants.LOGIC_NOT_DELETED_STR);
        renew.setVersion(ProductConstants.INITIAL_VERSION);
        renewRecordMapper.insert(renew);

        record.setHandledFlag(BoolStrEnum.TRUE.getCode());
        record.setUpdatedBy(String.valueOf(operatorId));
        record.setUpdatedAt(ProductDateRangeUtils.nowStr());
        expireRecordMapper.updateById(record);

        return renew.getId();
    }

    private int safeInt(String v) {
        if (v == null || v.isBlank()) return 0;
        try { return Integer.parseInt(v.trim()); } catch (Exception e) { return 0; }
    }

    /**
     * P1-7：简化 daysAhead 默认值逻辑，删除冗余私有方法 daysAheadAhead。
     * 原逻辑：daysAhead==null ? 30 : daysAheadAhead(daysAhead)
     * 其中 daysAheadAhead 在 daysAhead<0 时返回 30 —— 三元外层已判 null，私方法内的 null 判断冗余。
     * 修复：单表达式合并 null 与 <0 两种情况。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int generate(Integer daysAhead, Long operatorId) {
        int days = (daysAhead == null || daysAhead < 0) ? 30 : daysAhead;

        LocalDate today = LocalDate.now();
        LocalDate maxDate = today.plusDays(days);

        List<AurumCustomerHolding> holdings = customerHoldingMapper.selectList(
                new LambdaQueryWrapper<AurumCustomerHolding>()
                        .eq(AurumCustomerHolding::getHoldingStatus, HoldingStatusEnum.HOLDING.getCode())
                        .isNotNull(AurumCustomerHolding::getExpireDate));

        int count = 0;
        String now = ProductDateRangeUtils.nowStr();
        String opId = String.valueOf(operatorId);

        for (AurumCustomerHolding holding : holdings) {
            if (!StringUtils.hasText(holding.getExpireDate())) {
                continue;
            }

            LocalDate expireDate;
            try {
                expireDate = LocalDate.parse(holding.getExpireDate(), DATE_FORMATTER);
            } catch (Exception e) {
                continue;
            }

            if (expireDate.isBefore(today) || expireDate.isAfter(maxDate)) {
                continue;
            }

            Long existsCount = expireRecordMapper.selectCount(
                    new LambdaQueryWrapper<AurumProductExpireRecord>()
                            .eq(AurumProductExpireRecord::getHoldingId, holding.getId().toString())
                            .eq(AurumProductExpireRecord::getExpireDate, holding.getExpireDate()));

            if (existsCount != null && existsCount > 0) {
                continue;
            }

            long daysLeft = ChronoUnit.DAYS.between(today, expireDate);

            AurumProductExpireRecord record = new AurumProductExpireRecord();
            record.setProductId(holding.getProductId());
            record.setHoldingId(holding.getId().toString());
            record.setCustomerId(holding.getCustomerId());
            record.setExpireDate(holding.getExpireDate());
            record.setDaysLeft(String.valueOf(daysLeft));
            record.setExpireLevel(resolveLevel(daysLeft));
            record.setAmount(holding.getAmount());
            record.setCustomerCount("1");
            record.setHandledFlag(BoolStrEnum.FALSE.getCode());
            record.setCreatedBy(opId);
            record.setCreatedAt(now);
            record.setDeletedFlag(ProductConstants.LOGIC_NOT_DELETED_STR);
            record.setVersion(ProductConstants.INITIAL_VERSION);

            expireRecordMapper.insert(record);
            count++;
        }

        return count;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void handle(Long id, Long operatorId) {
        AurumProductExpireRecord record = expireRecordMapper.selectById(id);
        if (record == null) {
            throw new BizException(ErrorCodeEnum.EXPIRE_RECORD_NOT_EXIST);
        }

        record.setHandledFlag(BoolStrEnum.TRUE.getCode());
        record.setUpdatedBy(String.valueOf(operatorId));
        record.setUpdatedAt(ProductDateRangeUtils.nowStr());

        expireRecordMapper.updateById(record);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        AurumProductExpireRecord record = expireRecordMapper.selectById(id);
        if (record == null) {
            throw new BizException(ErrorCodeEnum.EXPIRE_RECORD_NOT_EXIST);
        }

        expireRecordMapper.deleteById(id);
    }

    /**
     * B6：阈值从 ProductBizProperties 读取（默认 7 / 30，保持原行为）。
     */
    private String resolveLevel(long daysLeft) {
        if (daysLeft <= bizProps.getExpireUrgentDays()) {
            return ExpireLevelEnum.URGENT.getCode();
        }
        if (daysLeft <= bizProps.getExpireImportantDays()) {
            return ExpireLevelEnum.IMPORTANT.getCode();
        }
        return ExpireLevelEnum.NORMAL.getCode();
    }
}
