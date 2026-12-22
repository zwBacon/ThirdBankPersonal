package com.target.ufs.product.service.impl.fee;

import com.target.ufs.common.core.exception.BizException;
import com.target.ufs.product.common.enums.AuditOperationTypeEnum;
import com.target.ufs.product.common.enums.BizTypeEnum;
import com.target.ufs.product.common.enums.BoolStrEnum;
import com.target.ufs.product.common.enums.ErrorCodeEnum;
import com.target.ufs.product.common.enums.FeeApplyScopeEnum;
import com.target.ufs.product.common.enums.FeeModeEnum;
import com.target.ufs.product.common.enums.FeeSceneEnum;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.target.ufs.product.common.ProductConstants;
import com.target.ufs.product.common.util.ProductDateRangeUtils;
import com.target.ufs.product.dto.request.fee.FeeSimulateRequest;
import com.target.ufs.product.dto.request.fee.ProductFeeSaveRequest;
import com.target.ufs.product.dto.response.fee.FeeSimulateResultVO;
import com.target.ufs.product.dto.response.fee.ProductFeeConfigVO;
import com.target.ufs.product.entity.audit.AurumAuditLog;
import com.target.ufs.product.entity.fee.AurumProductFeeCap;
import com.target.ufs.product.entity.fee.AurumProductFeeItem;
import com.target.ufs.product.entity.fee.AurumProductFeeWaiver;
import com.target.ufs.product.mapper.audit.AurumAuditLogMapper;
import com.target.ufs.product.mapper.fee.AurumProductFeeCapMapper;
import com.target.ufs.product.mapper.fee.AurumProductFeeItemMapper;
import com.target.ufs.product.mapper.fee.AurumProductFeeWaiverMapper;
import com.target.ufs.product.service.fee.ProductFeeService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ProductFeeServiceImpl implements ProductFeeService {

    private final AurumProductFeeItemMapper itemMapper;
    private final AurumProductFeeWaiverMapper waiverMapper;
    private final AurumProductFeeCapMapper capMapper;
    private final AurumAuditLogMapper auditLogMapper;

    @Override
    public ProductFeeConfigVO getFeeConfig(Long productId) {
        String pid = String.valueOf(productId);
        List<AurumProductFeeItem> items = itemMapper.selectList(
                new LambdaQueryWrapper<AurumProductFeeItem>()
                        .eq(AurumProductFeeItem::getProductId, pid)
                        .orderByAsc(AurumProductFeeItem::getId));
        List<AurumProductFeeWaiver> waivers = waiverMapper.selectList(
                new LambdaQueryWrapper<AurumProductFeeWaiver>()
                        .eq(AurumProductFeeWaiver::getProductId, pid));
        List<AurumProductFeeCap> caps = capMapper.selectList(
                new LambdaQueryWrapper<AurumProductFeeCap>()
                        .eq(AurumProductFeeCap::getProductId, pid));
        ProductFeeConfigVO vo = new ProductFeeConfigVO();
        vo.setProductId(productId);
        vo.setItems(items);
        vo.setWaivers(waivers);
        vo.setCap(caps.isEmpty() ? null : caps.get(0));
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveFeeConfig(ProductFeeSaveRequest req, Long operatorId) {
        String pid = String.valueOf(req.getProductId());
        String now = ProductDateRangeUtils.nowStr();
        String opId = String.valueOf(operatorId);

        itemMapper.delete(new LambdaQueryWrapper<AurumProductFeeItem>()
                .eq(AurumProductFeeItem::getProductId, pid));
        waiverMapper.delete(new LambdaQueryWrapper<AurumProductFeeWaiver>()
                .eq(AurumProductFeeWaiver::getProductId, pid));
        capMapper.delete(new LambdaQueryWrapper<AurumProductFeeCap>()
                .eq(AurumProductFeeCap::getProductId, pid));

        if (!CollectionUtils.isEmpty(req.getItems())) {
            for (ProductFeeSaveRequest.FeeItem src : req.getItems()) {
                checkNonNegative(src.getFeeValue(), "费用值");
                if (!StringUtils.hasText(src.getFeeName())) throw new BizException(ErrorCodeEnum.FEE_NAME_EMPTY);
                AurumProductFeeItem e = new AurumProductFeeItem();
                e.setProductId(pid);
                e.setFeeCategory(src.getFeeCategory());
                e.setFeeCode(src.getFeeCode());
                e.setFeeName(src.getFeeName());
                e.setFeeDesc(src.getFeeDesc());
                e.setFeeMode(StringUtils.hasText(src.getFeeMode()) ? src.getFeeMode() : FeeModeEnum.FIXED.getCode());
                e.setFeeValue(StringUtils.hasText(src.getFeeValue()) ? src.getFeeValue() : "0");
                e.setEnabledFlag(StringUtils.hasText(src.getEnabledFlag()) ? src.getEnabledFlag() : BoolStrEnum.TRUE.getCode());
                e.setEffectiveDate(src.getEffectiveDate());
                e.setCreatedBy(opId);
                e.setCreatedAt(now);
                e.setDeletedFlag(ProductConstants.LOGIC_NOT_DELETED_STR);
                itemMapper.insert(e);
            }
        }

        if (!CollectionUtils.isEmpty(req.getWaivers())) {
            for (ProductFeeSaveRequest.WaiverItem src : req.getWaivers()) {
                checkRatio(src.getDiscountRatio());
                if (!StringUtils.hasText(src.getWaiverName())) throw new BizException(ErrorCodeEnum.FEE_WAIVER_NAME_EMPTY);
                AurumProductFeeWaiver w = new AurumProductFeeWaiver();
                w.setProductId(pid);
                w.setWaiverCode(src.getWaiverCode());
                w.setWaiverName(src.getWaiverName());
                w.setWaiverDesc(src.getWaiverDesc());
                w.setApplyScope(src.getApplyScope());
                w.setDiscountRatio(StringUtils.hasText(src.getDiscountRatio()) ? src.getDiscountRatio() : "1.0000");
                w.setEnabledFlag(StringUtils.hasText(src.getEnabledFlag()) ? src.getEnabledFlag() : BoolStrEnum.TRUE.getCode());
                w.setCreatedBy(opId);
                w.setCreatedAt(now);
                w.setDeletedFlag(ProductConstants.LOGIC_NOT_DELETED_STR);
                waiverMapper.insert(w);
            }
        }

        if (req.getCap() != null) {
            ProductFeeSaveRequest.CapItem c = req.getCap();
            checkNonNegative(c.getSingleMax(), "单笔费用上限");
            checkNonNegative(c.getYearMax(), "年度费用上限");
            checkNonNegative(c.getCustomerMax(), "客户费用上限");
            AurumProductFeeCap cap = new AurumProductFeeCap();
            cap.setProductId(pid);
            cap.setSingleMax(c.getSingleMax());
            cap.setSingleMaxEnabled(c.getSingleMaxEnabled());
            cap.setYearMax(c.getYearMax());
            cap.setYearMaxEnabled(c.getYearMaxEnabled());
            cap.setCustomerMax(c.getCustomerMax());
            cap.setCustomerMaxEnabled(c.getCustomerMaxEnabled());
            cap.setCreatedBy(opId);
            cap.setCreatedAt(now);
            cap.setDeletedFlag(ProductConstants.LOGIC_NOT_DELETED_STR);
            capMapper.insert(cap);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteFeeConfig(Long productId) {
        String pid = String.valueOf(productId);
        itemMapper.delete(new LambdaQueryWrapper<AurumProductFeeItem>()
                .eq(AurumProductFeeItem::getProductId, pid));
        waiverMapper.delete(new LambdaQueryWrapper<AurumProductFeeWaiver>()
                .eq(AurumProductFeeWaiver::getProductId, pid));
        capMapper.delete(new LambdaQueryWrapper<AurumProductFeeCap>()
                .eq(AurumProductFeeCap::getProductId, pid));
    }

    /**
     * C 档：
     * <ul>
     *   <li>场景校验 → {@link FeeSceneEnum#isValid(String)}</li>
     *   <li>费用模式判断 → {@link FeeModeEnum#PERCENT}</li>
     *   <li>减免范围 → {@link FeeApplyScopeEnum}</li>
     * </ul>
     * P2：applyScope 支持逗号分隔多值（如 "VIP,NEW"），逐项匹配，任一命中即生效。
     */
    @Override
    public FeeSimulateResultVO simulate(Long productId, FeeSimulateRequest req) {
        if (!FeeSceneEnum.isValid(req.getScene())) {
            throw new BizException(ErrorCodeEnum.FEE_SCENE_INVALID);
        }
        BigDecimal amount = safeDecimal(req.getAmount());
        if (amount.signum() <= 0) throw new BizException(ErrorCodeEnum.RATE_AMOUNT_INVALID);

        String pid = String.valueOf(productId);
        List<AurumProductFeeItem> items = itemMapper.selectList(
                new LambdaQueryWrapper<AurumProductFeeItem>()
                        .eq(AurumProductFeeItem::getProductId, pid)
                        .eq(AurumProductFeeItem::getEnabledFlag, BoolStrEnum.TRUE.getCode()));
        if (items.isEmpty()) {
            FeeSimulateResultVO empty = new FeeSimulateResultVO();
            empty.setItems(new ArrayList<>());
            empty.setTotalBase("0.00");
            empty.setTotalActual("0.00");
            empty.setTotalWaived("0.00");
            empty.setSavingsRatio("0.0000");
            return empty;
        }

        boolean isVip = BoolStrEnum.toBoolSafe(req.getIsVip());
        boolean isNewCustomer = BoolStrEnum.toBoolSafe(req.getIsNewCustomer());

        List<AurumProductFeeWaiver> waivers = waiverMapper.selectList(
                new LambdaQueryWrapper<AurumProductFeeWaiver>()
                        .eq(AurumProductFeeWaiver::getProductId, pid)
                        .eq(AurumProductFeeWaiver::getEnabledFlag, BoolStrEnum.TRUE.getCode()));

        List<FeeSimulateResultVO.Item> results = new ArrayList<>();
        BigDecimal totalBase = BigDecimal.ZERO;
        BigDecimal totalActual = BigDecimal.ZERO;
        BigDecimal totalWaived = BigDecimal.ZERO;

        for (AurumProductFeeItem item : items) {
            BigDecimal base;
            if (FeeModeEnum.PERCENT.getCode().equals(item.getFeeMode())) {
                base = amount.multiply(safeDecimal(item.getFeeValue()))
                        .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            } else {
                base = safeDecimal(item.getFeeValue()).setScale(2, RoundingMode.HALF_UP);
            }

            BigDecimal waived = BigDecimal.ZERO;
            for (AurumProductFeeWaiver w : waivers) {
                // P2：applyScope 支持逗号分隔多值（如 "VIP,NEW"），逐项匹配
                if (matchApplyScope(w.getApplyScope(), isVip, isNewCustomer)) {
                    // discountRatio 表示"折后比例"，如 0.5 表示 5 折
                    BigDecimal discount = safeDecimal(w.getDiscountRatio());
                    BigDecimal discountedAmount = base.multiply(discount).setScale(2, RoundingMode.HALF_UP);
                    BigDecimal waive = base.subtract(discountedAmount);
                    waived = waived.add(waive);
                }
            }
            if (waived.compareTo(base) > 0) waived = base;
            BigDecimal actual = base.subtract(waived).setScale(2, RoundingMode.HALF_UP);

            FeeSimulateResultVO.Item r = new FeeSimulateResultVO.Item();
            r.setFeeName(item.getFeeName());
            r.setBaseAmount(base.toPlainString());
            r.setWaivedAmount(waived.toPlainString());
            r.setActualAmount(actual.toPlainString());
            results.add(r);

            totalBase = totalBase.add(base);
            totalWaived = totalWaived.add(waived);
            totalActual = totalActual.add(actual);
        }

        BigDecimal savingsRatio = totalBase.signum() > 0
                ? totalWaived.divide(totalBase, 4, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        FeeSimulateResultVO vo = new FeeSimulateResultVO();
        vo.setItems(results);
        vo.setTotalBase(totalBase.toPlainString());
        vo.setTotalActual(totalActual.toPlainString());
        vo.setTotalWaived(totalWaived.toPlainString());
        vo.setSavingsRatio(savingsRatio.toPlainString());
        return vo;
    }

    /**
     * P2：减免范围匹配。
     * <p>支持 applyScope 为逗号分隔多值（如 {@code "VIP,NEW"}），逐项匹配，任一命中即返回 true。</p>
     * <p>原实现用 {@code equals} 直接比对整串，多值时恒不命中。</p>
     */
    private boolean matchApplyScope(String applyScope, boolean isVip, boolean isNewCustomer) {
        if (!StringUtils.hasText(applyScope)) return false;
        for (String raw : applyScope.split(",")) {
            String scope = raw.trim();
            if (FeeApplyScopeEnum.VIP.getCode().equals(scope) && isVip) return true;
            if (FeeApplyScopeEnum.NEW.getCode().equals(scope) && isNewCustomer) return true;
            if (FeeApplyScopeEnum.ALL.getCode().equals(scope)) return true;
        }
        return false;
    }

    /**
     * C 档：bizType "FEE" → {@link BizTypeEnum#FEE}；operationType 列表 → {@link AuditOperationTypeEnum}。
     */
    @Override
    public List<AurumAuditLog> getFeeChangeLogs(Long productId) {
        return auditLogMapper.selectList(
                new LambdaQueryWrapper<AurumAuditLog>()
                        .eq(AurumAuditLog::getBizType, BizTypeEnum.FEE.getCode())
                        .eq(AurumAuditLog::getProductId, String.valueOf(productId))
                        // M20：只保留写操作、只保留费用接口 URI
                        .in(AurumAuditLog::getOperationType, List.of(
                                AuditOperationTypeEnum.CREATE.getCode(),
                                AuditOperationTypeEnum.UPDATE.getCode(),
                                AuditOperationTypeEnum.DELETE.getCode()))
                        .likeRight(AurumAuditLog::getRequestUri, "/product-center/product-fees")
                        .orderByDesc(AurumAuditLog::getCreatedAt));
    }

    private void checkNonNegative(String value, String field) {
        if (value == null || value.isBlank()) return;
        BigDecimal d;
        try { d = new BigDecimal(value); } catch (Exception e) {
            throw new BizException(ErrorCodeEnum.FEE_VALUE_INVALID, field);
        }
        if (d.signum() < 0) throw new BizException(ErrorCodeEnum.FEE_VALUE_NEGATIVE, field);
    }

    private void checkRatio(String value) {
        if (value == null || value.isBlank()) return;
        BigDecimal r;
        try { r = new BigDecimal(value); } catch (Exception e) {
            throw new BizException(ErrorCodeEnum.FEE_DISCOUNT_INVALID);
        }
        if (r.compareTo(BigDecimal.ZERO) < 0 || r.compareTo(BigDecimal.ONE) > 0) {
            throw new BizException(ErrorCodeEnum.FEE_DISCOUNT_RANGE);
        }
    }

    private BigDecimal safeDecimal(String v) {
        if (!StringUtils.hasText(v)) return BigDecimal.ZERO;
        try { return new BigDecimal(v); } catch (Exception e) { return BigDecimal.ZERO; }
    }
}
