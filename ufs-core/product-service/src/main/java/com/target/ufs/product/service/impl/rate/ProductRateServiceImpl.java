package com.target.ufs.product.service.impl.rate;

import com.target.ufs.common.core.exception.BizException;
import com.target.ufs.product.common.enums.AdjustTypeEnum;
import com.target.ufs.product.common.enums.ApprovalStatusEnum;
import com.target.ufs.product.common.enums.BoolStrEnum;
import com.target.ufs.product.common.enums.ErrorCodeEnum;
import com.target.ufs.product.common.enums.RateCustomerTypeEnum;
import com.target.ufs.product.common.enums.RateStrategyEnum;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.target.ufs.product.common.ProductConstants;
import com.target.ufs.product.common.util.ProductDateRangeUtils;
import com.target.ufs.product.dto.request.rate.ProductRateSaveRequest;
import com.target.ufs.product.dto.request.rate.RateSimulateRequest;
import com.target.ufs.product.dto.response.rate.ProductRateDetailVO;
import com.target.ufs.product.dto.response.rate.RateSimulateResultVO;
import com.target.ufs.product.entity.rate.AurumProductRateConfig;
import com.target.ufs.product.entity.rate.AurumProductRateStrategy;
import com.target.ufs.product.entity.rate.AurumProductRateTier;
import com.target.ufs.product.mapper.rate.AurumProductRateConfigMapper;
import com.target.ufs.product.mapper.rate.AurumProductRateStrategyMapper;
import com.target.ufs.product.mapper.rate.AurumProductRateTierMapper;
import com.target.ufs.product.service.rate.ProductRateChangeLogService;
import com.target.ufs.product.service.rate.ProductRateService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ProductRateServiceImpl extends ServiceImpl<AurumProductRateConfigMapper, AurumProductRateConfig>
        implements ProductRateService {

    private final AurumProductRateTierMapper tierMapper;
    private final AurumProductRateStrategyMapper strategyMapper;
    private final ProductRateChangeLogService rateChangeLogService;
    private final ObjectMapper objectMapper;

    @Override
    public ProductRateDetailVO getByProduct(Long productId) {
        String pid = String.valueOf(productId);
        List<AurumProductRateConfig> configs = this.list(
                new LambdaQueryWrapper<AurumProductRateConfig>().eq(AurumProductRateConfig::getProductId, pid));
        List<AurumProductRateTier> tiers = tierMapper.selectList(
                new LambdaQueryWrapper<AurumProductRateTier>()
                        .eq(AurumProductRateTier::getProductId, pid)
                        .orderByAsc(AurumProductRateTier::getSortOrder));
        List<AurumProductRateStrategy> strategies = strategyMapper.selectList(
                new LambdaQueryWrapper<AurumProductRateStrategy>().eq(AurumProductRateStrategy::getProductId, pid));
        ProductRateDetailVO vo = new ProductRateDetailVO();
        vo.setProductId(productId);
        vo.setRateConfig(configs.isEmpty() ? null : configs.get(0));
        vo.setTiers(tiers);
        vo.setStrategies(strategies);
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveRateConfig(ProductRateSaveRequest request, Long operatorId) {
        String pid = String.valueOf(request.getProductId());
        String now = ProductDateRangeUtils.nowStr();
        String opId = String.valueOf(operatorId);

        List<AurumProductRateConfig> oldConfigs = this.list(
                new LambdaQueryWrapper<AurumProductRateConfig>().eq(AurumProductRateConfig::getProductId, pid));
        AurumProductRateConfig oldConfig = oldConfigs.isEmpty() ? null : oldConfigs.get(0);

        this.remove(new LambdaQueryWrapper<AurumProductRateConfig>()
                .eq(AurumProductRateConfig::getProductId, pid));
        tierMapper.delete(new LambdaQueryWrapper<AurumProductRateTier>()
                .eq(AurumProductRateTier::getProductId, pid));
        strategyMapper.delete(new LambdaQueryWrapper<AurumProductRateStrategy>()
                .eq(AurumProductRateStrategy::getProductId, pid));

        AurumProductRateConfig config = new AurumProductRateConfig();
        config.setProductId(pid);
        config.setRateType(request.getRateType());
        config.setBaseRate(request.getBaseRate());
        config.setFloatBase(request.getFloatBase());
        config.setFloatValue(request.getFloatValue());
        config.setInterestCalcMode(request.getInterestCalcMode());
        config.setInterestBaseDays(request.getInterestBaseDays());
        config.setApprovalStatus(ApprovalStatusEnum.DRAFT.getCode());
        config.setCreatedBy(opId);
        config.setCreatedAt(now);
        config.setDeletedFlag(ProductConstants.LOGIC_NOT_DELETED_STR);
        this.save(config);
        Long configId = config.getId();

        if (!CollectionUtils.isEmpty(request.getTiers())) {
            for (ProductRateSaveRequest.TierItem src : request.getTiers()) {
                AurumProductRateTier tier = new AurumProductRateTier();
                tier.setProductId(pid);
                tier.setRateConfigId(String.valueOf(configId));
                tier.setTermKey(src.getTermKey());
                tier.setAmountKey(src.getAmountKey());
                tier.setTermLabel(src.getTermLabel());
                tier.setAmountMin(src.getAmountMin());
                tier.setAmountMax(src.getAmountMax());
                tier.setRate(src.getRate());
                tier.setSortOrder(src.getSortOrder());
                tier.setCreatedBy(opId);
                tier.setCreatedAt(now);
                tier.setDeletedFlag(ProductConstants.LOGIC_NOT_DELETED_STR);
                tierMapper.insert(tier);
            }
        }

        if (!CollectionUtils.isEmpty(request.getStrategies())) {
            for (ProductRateSaveRequest.StrategyItem src : request.getStrategies()) {
                AurumProductRateStrategy s = new AurumProductRateStrategy();
                s.setProductId(pid);
                s.setRateConfigId(String.valueOf(configId));
                s.setStrategyCode(src.getStrategyCode());
                s.setStrategyName(src.getStrategyName());
                s.setStrategyDesc(src.getStrategyDesc());
                s.setAdjustType(src.getAdjustType());
                s.setAdjustValue(src.getAdjustValue());
                // P4：与项目其他处保持一致，用 BoolStrEnum.toBoolSafe 而非 Boolean.parseBoolean
                s.setEnabledFlag(BoolStrEnum.toBoolSafe(src.getEnabledFlag())
                        ? BoolStrEnum.TRUE.getCode() : BoolStrEnum.FALSE.getCode());
                s.setCreatedBy(opId);
                s.setCreatedAt(now);
                s.setDeletedFlag(ProductConstants.LOGIC_NOT_DELETED_STR);
                strategyMapper.insert(s);
            }
        }

        String oldSnapshot = buildSnapshot(oldConfig);
        String newSnapshot = buildSnapshot(config);
        rateChangeLogService.log(request.getProductId(), "RATE", "RATE_CONFIG",
                "保存利率配置", oldSnapshot, newSnapshot, operatorId);
    }

    /**
     * C 档：策略编码 / 客户类型 / 调整类型全部枚举化。
     * <p>说明：{@code "APP"} 为 {@code req.getChannelCode()} 业务数据（渠道编码），非枚举，保留字面量。</p>
     */
    @Override
    public RateSimulateResultVO simulate(Long productId, RateSimulateRequest req) {
        if (!StringUtils.hasText(req.getAmount())) throw new BizException(ErrorCodeEnum.RATE_AMOUNT_INVALID);
        BigDecimal amount;
        try {
            amount = new BigDecimal(req.getAmount());
        } catch (Exception e) {
            throw new BizException(ErrorCodeEnum.RATE_AMOUNT_INVALID);
        }
        if (amount.signum() <= 0) throw new BizException(ErrorCodeEnum.RATE_AMOUNT_INVALID);

        String pid = String.valueOf(productId);
        AurumProductRateConfig config = this.getOne(
                new LambdaQueryWrapper<AurumProductRateConfig>()
                        .eq(AurumProductRateConfig::getProductId, pid)
                        .last("LIMIT 1"));
        if (config == null) throw new BizException(ErrorCodeEnum.PRODUCT_NOT_EXIST);

        AurumProductRateTier tier = null;
        List<AurumProductRateTier> tiers = tierMapper.selectList(
                new LambdaQueryWrapper<AurumProductRateTier>()
                        .eq(AurumProductRateTier::getProductId, pid));
        for (AurumProductRateTier t : tiers) {
            if (StringUtils.hasText(req.getTermKey()) && !req.getTermKey().equals(t.getTermKey())) continue;
            if (StringUtils.hasText(req.getAmountKey()) && !req.getAmountKey().equals(t.getAmountKey())) continue;
            tier = t;
            break;
        }
        if (tier == null) throw new BizException(ErrorCodeEnum.RATE_AMOUNT_TIER_NOT_EXIST);

        BigDecimal appliedRate = safeDecimal(tier.getRate());

        List<AurumProductRateStrategy> strategies = strategyMapper.selectList(
                new LambdaQueryWrapper<AurumProductRateStrategy>()
                        .eq(AurumProductRateStrategy::getProductId, pid)
                        .eq(AurumProductRateStrategy::getEnabledFlag, BoolStrEnum.TRUE.getCode()));
        for (AurumProductRateStrategy s : strategies) {
            boolean matched = false;
            if (RateStrategyEnum.VIP.getCode().equals(s.getStrategyCode())
                    && RateCustomerTypeEnum.VIP.getCode().equals(req.getCustomerType())) {
                matched = true;
            }
            if (RateStrategyEnum.NEW_CUSTOMER.getCode().equals(s.getStrategyCode())
                    && RateCustomerTypeEnum.NEW.getCode().equals(req.getCustomerType())) {
                matched = true;
            }
            if (RateStrategyEnum.APP_CHANNEL.getCode().equals(s.getStrategyCode())
                    && "APP".equals(req.getChannelCode())) {
                matched = true;
            }
            if (matched) {
                BigDecimal adj = safeDecimal(s.getAdjustValue());
                if (AdjustTypeEnum.ADD.getCode().equals(s.getAdjustType())) appliedRate = appliedRate.add(adj);
                else if (AdjustTypeEnum.SUB.getCode().equals(s.getAdjustType())) appliedRate = appliedRate.subtract(adj);
            }
        }

        BigDecimal years = resolveTermYears(req.getTermKey());

        BigDecimal interest = amount.multiply(appliedRate)
                .multiply(years)
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        BigDecimal bankCost = interest;
        BigDecimal assetYieldRate = safeDecimal(config.getAssetYieldRate());
        BigDecimal assetYield = amount.multiply(assetYieldRate)
                .multiply(years)
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        BigDecimal spread = assetYield.subtract(bankCost);
        BigDecimal spreadRate = amount.signum() > 0
                ? spread.divide(amount, 4, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        RateSimulateResultVO vo = new RateSimulateResultVO();
        vo.setAppliedRate(appliedRate.setScale(4, RoundingMode.HALF_UP).toPlainString());
        vo.setInterest(interest.toPlainString());
        vo.setBankCost(bankCost.toPlainString());
        vo.setAssetYield(assetYield.toPlainString());
        vo.setSpread(spread.toPlainString());
        vo.setSpreadRate(spreadRate.toPlainString());
        return vo;
    }

    private BigDecimal resolveTermYears(String termKey) {
        if (!StringUtils.hasText(termKey)) return BigDecimal.ONE;
        try {
            if (termKey.endsWith("Y")) {
                return new BigDecimal(termKey.substring(0, termKey.length() - 1));
            }
            if (termKey.endsWith("M")) {
                return new BigDecimal(termKey.substring(0, termKey.length() - 1))
                        .divide(BigDecimal.valueOf(12), 4, RoundingMode.HALF_UP);
            }
            if (termKey.endsWith("D")) {
                return new BigDecimal(termKey.substring(0, termKey.length() - 1))
                        .divide(BigDecimal.valueOf(365), 4, RoundingMode.HALF_UP);
            }
        } catch (Exception ignored) {
        }
        return BigDecimal.ONE;
    }

    private BigDecimal safeDecimal(String v) {
        if (!StringUtils.hasText(v)) return BigDecimal.ZERO;
        try { return new BigDecimal(v); } catch (Exception e) { return BigDecimal.ZERO; }
    }

    private String buildSnapshot(AurumProductRateConfig config) {
        if (config == null) return null;
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("rateType", config.getRateType());
        map.put("baseRate", config.getBaseRate());
        try { return objectMapper.writeValueAsString(map); } catch (Exception e) { return "{}"; }
    }
}
