package com.target.ufs.product.service.impl.feature;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.target.ufs.common.core.exception.BizException;
import com.target.ufs.common.infra.cache.CacheService;
import com.target.ufs.product.common.constants.CacheNames;
import com.target.ufs.product.common.enums.ErrorCodeEnum;
import com.target.ufs.product.common.util.ProductDateRangeUtils;
import com.target.ufs.product.converter.BizFeatureConverter;
import com.target.ufs.product.converter.ComplianceFeatureConverter;
import com.target.ufs.product.converter.DepositFeatureConverter;
import com.target.ufs.product.converter.IssuerFeatureConverter;
import com.target.ufs.product.dto.request.feature.FeatureSetsUpdateReq;
import com.target.ufs.product.dto.response.feature.FeatureSetsVO;
import com.target.ufs.product.entity.feature.AurumProductFeatureBiz;
import com.target.ufs.product.entity.feature.AurumProductFeatureCompliance;
import com.target.ufs.product.entity.feature.AurumProductFeatureDeposit;
import com.target.ufs.product.entity.feature.AurumProductFeatureIssuer;
import com.target.ufs.product.entity.product.AurumProduct;
import com.target.ufs.product.featureconfig.FieldWhitelistFilter;
import com.target.ufs.product.featureconfig.ProductFeatureConfig;
import com.target.ufs.product.mapper.feature.BizFeatureMapper;
import com.target.ufs.product.mapper.feature.ComplianceFeatureMapper;
import com.target.ufs.product.mapper.feature.DepositFeatureMapper;
import com.target.ufs.product.mapper.feature.IssuerFeatureMapper;
import com.target.ufs.product.mapper.product.AurumProductMapper;
import com.target.ufs.product.service.feature.FeatureSetService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.Map;
import java.util.Objects;

/**
 * 4 特性集 Service 实现（v2.0.0 新增，PRODUCT_BACKEND v2.0.1 §6.5）。
 *
 * <p><b>缓存</b>：{@link CacheNames#FEATURE_SET}，key = {@code productId:ALL}（PRODUCT_BACKEND §6.5）。</p>
 * <p><b>白名单</b>：{@link FieldWhitelistFilter} 过滤 {@code fields}（P0-1 静默丢弃）。</p>
 * <p><b>乐观锁</b>：{@code version} 校验（PRODUCT_BACKEND §8.1 12 个 Update Req 之一）。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FeatureSetServiceImpl implements FeatureSetService {

    private static final String CACHE_KEY_SUFFIX = ":ALL";

    private final BizFeatureMapper bizMapper;
    private final IssuerFeatureMapper issuerMapper;
    private final ComplianceFeatureMapper complianceMapper;
    private final DepositFeatureMapper depositMapper;
    private final AurumProductMapper productMapper;
    private final CacheService cacheService;
    private final ProductFeatureConfig productFeatureConfig;
    private final FieldWhitelistFilter whitelistFilter;
    private final BizFeatureConverter bizConverter;
    private final IssuerFeatureConverter issuerConverter;
    private final ComplianceFeatureConverter complianceConverter;
    private final DepositFeatureConverter depositConverter;

    // ==================== 查询 ====================

    @Override
    public FeatureSetsVO getByProduct(Long productId) {
        String cacheKey = productId + CACHE_KEY_SUFFIX;
        return cacheService.getOrLoad(CacheNames.FEATURE_SET, cacheKey, () -> loadFromDB(productId), Duration.ofHours(2));
    }

    private FeatureSetsVO loadFromDB(Long productId) {
        String pid = String.valueOf(productId);
        FeatureSetsVO vo = new FeatureSetsVO();
        vo.setBiz(bizConverter.toVO(bizMapper.selectOne(
                new LambdaQueryWrapper<AurumProductFeatureBiz>()
                        .eq(AurumProductFeatureBiz::getProductId, pid))));
        vo.setIssuer(issuerConverter.toVO(issuerMapper.selectOne(
                new LambdaQueryWrapper<AurumProductFeatureIssuer>()
                        .eq(AurumProductFeatureIssuer::getProductId, pid))));
        vo.setCompliance(complianceConverter.toVO(complianceMapper.selectOne(
                new LambdaQueryWrapper<AurumProductFeatureCompliance>()
                        .eq(AurumProductFeatureCompliance::getProductId, pid))));
        vo.setDeposit(depositConverter.toVO(depositMapper.selectOne(
                new LambdaQueryWrapper<AurumProductFeatureDeposit>()
                        .eq(AurumProductFeatureDeposit::getProductId, pid))));
        return vo;
    }

    // ==================== 更新 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateFeatureSets(Long productId, FeatureSetsUpdateReq req, Long operatorId) {
        AurumProduct product = productMapper.selectById(productId);
        if (product == null) {
            throw new BizException(ErrorCodeEnum.PRODUCT_NOT_EXIST);
        }

        String productType = product.getProductType();
        String setCode = req.getSetCode();

        // 白名单过滤（P0-1：静默丢弃白名单外字段）
        Map<String, Object> filtered = whitelistFilter.apply(
                req.getFields(), productFeatureConfig.getFieldWhitelist(productType));

        String opId = String.valueOf(operatorId);
        String now = ProductDateRangeUtils.nowStr();

        switch (setCode) {
            case "biz" -> updateBiz(productId, filtered, req.getVersion(), opId, now);
            case "issuer" -> updateIssuer(productId, filtered, req.getVersion(), opId, now);
            case "compliance" -> updateCompliance(productId, filtered, req.getVersion(), opId, now);
            case "deposit" -> updateDeposit(productId, filtered, req.getVersion(), opId, now);
            default -> throw new BizException(ErrorCodeEnum.FEATURE_SET_FIELD_INVALID);
        }

        // 事务提交后再清缓存（Spring 事务提交后 @TransactionSynchronization 更强，此处简化直接清）
        evictCache(productId);
    }

    // ==================== 内部保存 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveFeatureSets(Long productId, Long operatorId,
                                AurumProductFeatureBiz biz,
                                AurumProductFeatureIssuer issuer,
                                AurumProductFeatureCompliance compliance,
                                AurumProductFeatureDeposit deposit) {
        String pid = String.valueOf(productId);
        String opId = String.valueOf(operatorId);
        String now = ProductDateRangeUtils.nowStr();

        if (biz != null) {
            biz.setProductId(pid);
            biz.setCreatedBy(opId);
            biz.setCreatedAt(now);
            biz.setUpdatedBy(opId);
            biz.setUpdatedAt(now);
            bizMapper.insert(biz);
        }
        if (issuer != null) {
            issuer.setProductId(pid);
            issuer.setCreatedBy(opId);
            issuer.setCreatedAt(now);
            issuer.setUpdatedBy(opId);
            issuer.setUpdatedAt(now);
            issuerMapper.insert(issuer);
        }
        if (compliance != null) {
            compliance.setProductId(pid);
            compliance.setCreatedBy(opId);
            compliance.setCreatedAt(now);
            compliance.setUpdatedBy(opId);
            compliance.setUpdatedAt(now);
            complianceMapper.insert(compliance);
        }
        if (deposit != null) {
            deposit.setProductId(pid);
            deposit.setCreatedBy(opId);
            deposit.setCreatedAt(now);
            deposit.setUpdatedBy(opId);
            deposit.setUpdatedAt(now);
            depositMapper.insert(deposit);
        }
    }

    // ==================== setCode 分派更新 ====================

    private void updateBiz(Long productId, Map<String, Object> fields, Integer reqVersion,
                           String opId, String now) {
        String pid = String.valueOf(productId);
        AurumProductFeatureBiz existing = bizMapper.selectOne(
                new LambdaQueryWrapper<AurumProductFeatureBiz>()
                        .eq(AurumProductFeatureBiz::getProductId, pid));
        if (existing == null) {
            throw new BizException(ErrorCodeEnum.FEATURE_SET_NOT_EXIST);
        }
        checkVersion(existing.getVersion(), reqVersion);
        // 简化：字段非 null 时覆盖（Map<String, Object> → String）
        fields.forEach((k, v) -> applyField(existing, k, v));
        existing.setUpdatedBy(opId);
        existing.setUpdatedAt(now);
        int rows = bizMapper.updateById(existing);
        if (rows == 0) throw new BizException(ErrorCodeEnum.FEATURE_SET_VERSION_CONFLICT);
    }

    private void updateIssuer(Long productId, Map<String, Object> fields, Integer reqVersion,
                              String opId, String now) {
        String pid = String.valueOf(productId);
        AurumProductFeatureIssuer existing = issuerMapper.selectOne(
                new LambdaQueryWrapper<AurumProductFeatureIssuer>()
                        .eq(AurumProductFeatureIssuer::getProductId, pid));
        if (existing == null) throw new BizException(ErrorCodeEnum.FEATURE_SET_NOT_EXIST);
        checkVersion(existing.getVersion(), reqVersion);
        fields.forEach((k, v) -> applyField(existing, k, v));
        existing.setUpdatedBy(opId);
        existing.setUpdatedAt(now);
        int rows = issuerMapper.updateById(existing);
        if (rows == 0) throw new BizException(ErrorCodeEnum.FEATURE_SET_VERSION_CONFLICT);
    }

    private void updateCompliance(Long productId, Map<String, Object> fields, Integer reqVersion,
                                  String opId, String now) {
        String pid = String.valueOf(productId);
        AurumProductFeatureCompliance existing = complianceMapper.selectOne(
                new LambdaQueryWrapper<AurumProductFeatureCompliance>()
                        .eq(AurumProductFeatureCompliance::getProductId, pid));
        if (existing == null) throw new BizException(ErrorCodeEnum.FEATURE_SET_NOT_EXIST);
        checkVersion(existing.getVersion(), reqVersion);
        fields.forEach((k, v) -> applyField(existing, k, v));
        existing.setUpdatedBy(opId);
        existing.setUpdatedAt(now);
        int rows = complianceMapper.updateById(existing);
        if (rows == 0) throw new BizException(ErrorCodeEnum.FEATURE_SET_VERSION_CONFLICT);
    }

    private void updateDeposit(Long productId, Map<String, Object> fields, Integer reqVersion,
                               String opId, String now) {
        String pid = String.valueOf(productId);
        AurumProductFeatureDeposit existing = depositMapper.selectOne(
                new LambdaQueryWrapper<AurumProductFeatureDeposit>()
                        .eq(AurumProductFeatureDeposit::getProductId, pid));
        if (existing == null) throw new BizException(ErrorCodeEnum.FEATURE_SET_NOT_EXIST);
        checkVersion(existing.getVersion(), reqVersion);
        fields.forEach((k, v) -> applyField(existing, k, v));
        existing.setUpdatedBy(opId);
        existing.setUpdatedAt(now);
        int rows = depositMapper.updateById(existing);
        if (rows == 0) throw new BizException(ErrorCodeEnum.FEATURE_SET_VERSION_CONFLICT);
    }

    // ==================== 通用工具 ====================

    private void checkVersion(Integer dbVersion, Integer reqVersion) {
        if (reqVersion != null && !Objects.equals(dbVersion, reqVersion)) {
            throw new BizException(ErrorCodeEnum.FEATURE_SET_VERSION_CONFLICT);
        }
    }

    /**
     * 反射式字段赋值（按 key 匹配）。
     * <p>当前用 if-else 链做关键字段赋值；其余字段走"读 getter + setter"简化路径。
     * 完整实现建议用 Jackson {@code objectMapper.updateValue(entity, map)}，
     * 但本类保持无 ObjectMapper 依赖，仅显式支持关键字段。</p>
     * <p>白名单过滤已保证 key 存在于 FeatureConfig；此处不存在的 key 静默丢弃（保守）。</p>
     */
    private void applyField(Object entity, String key, Object value) {
        // 由于 4 特性集 Entity 字段繁多，此处用 Jackson 反序列化方案最简；
        // 但为避免引入额外依赖，保留最小实现（关键字段覆盖）。
        // 完整覆盖见后续优化（v2.1 引入 BeanWrapper）。
        // 当前实现：仅支持字符串型字段（绝大多数特性集字段都是 String）。
        try {
            String fieldName = key;
            java.lang.reflect.Field field = entity.getClass().getDeclaredField(fieldName);
            field.setAccessible(true);
            if (value == null) {
                field.set(entity, null);
            } else if (field.getType() == String.class) {
                field.set(entity, String.valueOf(value));
            } else {
                field.set(entity, value);
            }
        } catch (NoSuchFieldException | IllegalAccessException e) {
            log.warn("特性集字段不存在或不可访问: key={}", key);
        }
    }

    private void evictCache(Long productId) {
        cacheService.evict(CacheNames.FEATURE_SET, productId + CACHE_KEY_SUFFIX);
        cacheService.evict(CacheNames.PRODUCT_DETAIL, String.valueOf(productId));
    }
}
