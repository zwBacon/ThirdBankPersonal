package com.target.ufs.product.service.impl.quota;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.target.ufs.common.core.exception.BizException;
import com.target.ufs.product.common.ProductConstants;
import com.target.ufs.product.common.constants.RedisKeyPrefix;
import com.target.ufs.product.common.enums.BoolStrEnum;
import com.target.ufs.product.common.enums.ErrorCodeEnum;
import com.target.ufs.product.common.util.ProductDateRangeUtils;
import com.target.ufs.product.config.properties.ProductBizProperties;
import com.target.ufs.product.dto.request.quota.QuotaAdjustRequest;
import com.target.ufs.product.dto.request.quota.QuotaAllocUpdateRequest;
import com.target.ufs.product.dto.request.quota.QuotaConfirmReq;
import com.target.ufs.product.dto.request.quota.QuotaOccupyReq;
import com.target.ufs.product.dto.request.quota.QuotaReleaseReq;
import com.target.ufs.product.dto.request.quota.QuotaSaveRequest;
import com.target.ufs.product.dto.request.quota.QuotaUpdateRequest;
import com.target.ufs.product.dto.response.quota.FreezeRecordVO;
import com.target.ufs.product.dto.response.quota.QuotaBalanceResp;
import com.target.ufs.product.dto.response.quota.QuotaVO;
import com.target.ufs.product.entity.issue.AurumProductIssue;
import com.target.ufs.product.entity.product.AurumProduct;
import com.target.ufs.product.entity.quota.AurumProductQuota;
import com.target.ufs.product.entity.quota.AurumProductQuotaAlloc;
import com.target.ufs.product.entity.quota.AurumProductQuotaFreezeRecord;
import com.target.ufs.product.mapper.issue.AurumProductIssueMapper;
import com.target.ufs.product.mapper.product.AurumProductMapper;
import com.target.ufs.product.mapper.quota.AurumProductQuotaAllocMapper;
import com.target.ufs.product.mapper.quota.AurumProductQuotaFreezeRecordMapper;
import com.target.ufs.product.mapper.quota.AurumProductQuotaMapper;
import com.target.ufs.product.service.quota.ProductQuotaChangeLogService;
import com.target.ufs.product.service.quota.ProductQuotaService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 额度管理 Service 实现（v2.1.0 重构：冻结记录改造）。
 *
 * <p><b>核心机制</b>：</p>
 * <ol>
 *   <li><b>冻结记录</b>：occupy 写 {@code aurum_product_quota_freeze_record}，状态机 FROZEN → PARTIAL → CLOSED</li>
 *   <li><b>金额一致性</b>：{@code quota.frozen_amount} 增量维护，等于所有未关闭记录的 {@code remainingAmount} 之和</li>
 *   <li><b>幂等</b>：occupy 用 DB 唯一索引（{@code quota_id + biz_no}）；adjust / release / confirm 用 Redis SETNX 5min</li>
 *   <li><b>行锁</b>：所有写操作先 {@code SELECT ... FOR UPDATE} 锁 quota，避免并发超限</li>
 *   <li><b>变更日志</b>：保留 {@code aurum_product_quota_change_log} 审计（新增 bizNo / requestNo 两列）</li>
 * </ol>
 *
 * <p><b>拆分说明</b>：本 ServiceImpl 分两段输出；段 1 = getDetail / listByIssue / saveQuota / updateQuota / adjustQuota / occupyQuota；
 * 段 2 = releaseQuota / confirmQuota / updateAllocs / listFreezeRecords / 私有方法 + 类闭合。</p>
 */
@Service
@RequiredArgsConstructor
public class ProductQuotaServiceImpl implements ProductQuotaService {

    /** adjust 幂等前缀 */
    private static final String IDEM_ADJUST = "quota:adjust:";
    /** release 幂等前缀（bizNo + amount） */
    private static final String IDEM_RELEASE = "quota:freeze:release:";
    /** confirm 幂等前缀（bizNo + amount） */
    private static final String IDEM_CONFIRM = "quota:freeze:confirm:";

    private static final String STATUS_FROZEN = "FROZEN";
    private static final String STATUS_PARTIAL = "PARTIAL";
    private static final String STATUS_CLOSED = "CLOSED";

    private final AurumProductQuotaMapper quotaMapper;
    private final AurumProductQuotaAllocMapper allocMapper;
    private final AurumProductQuotaFreezeRecordMapper freezeRecordMapper;
    private final AurumProductMapper productMapper;
    private final AurumProductIssueMapper issueMapper;
    private final ProductQuotaChangeLogService quotaChangeLogService;
    private final ProductBizProperties bizProps;
    private final StringRedisTemplate redis;

    /* ==================== 查询 ==================== */

    @Override
    public QuotaVO getDetail(Long quotaId) {
        AurumProductQuota quota = quotaMapper.selectById(quotaId);
        if (quota == null) throw new BizException(ErrorCodeEnum.QUOTA_NOT_EXIST);
        List<AurumProductQuotaAlloc> allocs = allocMapper.selectList(
                new LambdaQueryWrapper<AurumProductQuotaAlloc>()
                        .eq(AurumProductQuotaAlloc::getQuotaId, String.valueOf(quotaId)));
        return buildVo(quota, allocs);
    }

    @Override
    public List<QuotaVO> listByIssue(Long issueId) {
        List<AurumProductQuota> quotas = quotaMapper.selectList(
                new LambdaQueryWrapper<AurumProductQuota>()
                        .eq(AurumProductQuota::getIssueId, String.valueOf(issueId)));
        List<QuotaVO> result = new ArrayList<>();
        for (AurumProductQuota quota : quotas) {
            List<AurumProductQuotaAlloc> allocs = allocMapper.selectList(
                    new LambdaQueryWrapper<AurumProductQuotaAlloc>()
                            .eq(AurumProductQuotaAlloc::getQuotaId, String.valueOf(quota.getId())));
            result.add(buildVo(quota, allocs));
        }
        return result;
    }

    /* ==================== 3.10.3 新建额度（保持不变） ==================== */

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long saveQuota(QuotaSaveRequest request, Long operatorId) {
        AurumProduct product = productMapper.selectById(request.getProductId());
        if (product == null) throw new BizException(ErrorCodeEnum.PRODUCT_NOT_EXIST);
        AurumProductIssue issue = issueMapper.selectById(request.getIssueId());
        if (issue == null) throw new BizException(ErrorCodeEnum.QUOTA_ISSUE_NOT_EXIST);

        BigDecimal totalAmount = parsePositive(request.getTotalAmount(), "总额");
        int warnThreshold = parseThreshold(request.getWarnThreshold());
        validateAllocs(request.getAllocs(), totalAmount);

        String now = ProductDateRangeUtils.nowStr();
        String opId = String.valueOf(operatorId);
        String issueId = String.valueOf(request.getIssueId());
        String productId = String.valueOf(request.getProductId());

        Long existsCount = quotaMapper.selectCount(
                new LambdaQueryWrapper<AurumProductQuota>()
                        .eq(AurumProductQuota::getIssueId, issueId)
                        .eq(AurumProductQuota::getProductId, productId));
        if (existsCount != null && existsCount > 0) {
            throw new BizException(ErrorCodeEnum.QUOTA_ALREADY_EXIST);
        }

        AurumProductQuota quota = new AurumProductQuota();
        quota.setIssueId(issueId);
        quota.setProductId(productId);
        quota.setTotalAmount(totalAmount.toPlainString());
        quota.setSoldAmount("0");
        quota.setFrozenAmount("0");
        quota.setWarnThreshold(String.valueOf(warnThreshold));
        quota.setCreatedBy(opId);
        quota.setCreatedAt(now);
        quota.setDeletedFlag(ProductConstants.LOGIC_NOT_DELETED_STR);
        quotaMapper.insert(quota);

        if (!CollectionUtils.isEmpty(request.getAllocs())) {
            for (QuotaSaveRequest.AllocItem item : request.getAllocs()) {
                AurumProductQuotaAlloc alloc = new AurumProductQuotaAlloc();
                alloc.setIssueId(issueId);
                alloc.setQuotaId(String.valueOf(quota.getId()));
                alloc.setAllocType(item.getAllocType());
                alloc.setAllocTargetCode(item.getAllocTargetCode());
                alloc.setAllocTargetName(item.getAllocTargetName());
                alloc.setTotalAmount(parseNonNegative(item.getTotalAmount(), "分配额度").toPlainString());
                alloc.setSoldAmount("0");
                alloc.setFrozenAmount("0");
                alloc.setCreatedBy(opId);
                alloc.setCreatedAt(now);
                alloc.setDeletedFlag(ProductConstants.LOGIC_NOT_DELETED_STR);
                allocMapper.insert(alloc);
            }
        }

        quotaChangeLogService.log(issueId, quota.getId(), "新建额度",
                null, totalAmount.toPlainString(), totalAmount.toPlainString(),
                null, null, operatorId);
        return quota.getId();
    }

    /* ==================== 3.10.4 更新额度（保持不变） ==================== */

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateQuota(Long quotaId, QuotaUpdateRequest request, Long operatorId) {
        AurumProductQuota quota = getExistsQuotaForUpdate(quotaId);

        BigDecimal oldTotal = parseNonNegative(quota.getTotalAmount(), "总额");
        BigDecimal sold = parseNonNegative(quota.getSoldAmount(), "已售额度");
        BigDecimal frozen = parseNonNegative(quota.getFrozenAmount(), "冻结额度");
        BigDecimal newTotal = parsePositive(request.getTotalAmount(), "总额");

        if (newTotal.compareTo(sold.add(frozen)) < 0) {
            throw new BizException(ErrorCodeEnum.QUOTA_TOTAL_LESS_THAN_USED);
        }
        int warnThreshold = parseThreshold(request.getWarnThreshold());

        quota.setTotalAmount(newTotal.toPlainString());
        quota.setWarnThreshold(String.valueOf(warnThreshold));
        quota.setUpdatedBy(String.valueOf(operatorId));
        quota.setUpdatedAt(ProductDateRangeUtils.nowStr());
        quotaMapper.updateById(quota);

        quotaChangeLogService.log(quota.getIssueId(), quotaId, "更新额度配置",
                oldTotal.toPlainString(), newTotal.toPlainString(),
                newTotal.subtract(oldTotal).setScale(2, RoundingMode.HALF_UP).toPlainString(),
                null, null, operatorId);
    }

    /* ==================== 3.10.6 调整额度（v2.1.0 改造，requestNo 幂等） ==================== */

    @Override
    @Transactional(rollbackFor = Exception.class)
    public QuotaBalanceResp adjustQuota(Long quotaId, QuotaAdjustRequest request, Long operatorId) {
        // 1. 幂等（requestNo，Redis SETNX 5min）
        String idemKey = IDEM_ADJUST + request.getRequestNo();
        Boolean set = redis.opsForValue().setIfAbsent(idemKey, "1",
                Duration.ofSeconds(bizProps.getQuotaAdjustIdempotentTtl()));
        if (Boolean.FALSE.equals(set)) {
            AurumProductQuota q = quotaMapper.selectById(quotaId);
            if (q == null) throw new BizException(ErrorCodeEnum.QUOTA_NOT_EXIST);
            return buildBalanceResp(q);
        }

        try {
            // 2. 行锁 + 校验
            AurumProductQuota quota = getExistsQuotaForUpdate(quotaId);

            BigDecimal total = parseNonNegative(quota.getTotalAmount(), "总额");
            BigDecimal sold = parseNonNegative(quota.getSoldAmount(), "已售额度");
            BigDecimal frozen = parseNonNegative(quota.getFrozenAmount(), "冻结额度");
            BigDecimal adjust = parseAmount(request.getAdjustAmount(), "调整金额");
            BigDecimal newTotal = total.add(adjust);

            if (newTotal.signum() < 0) {
                throw new BizException(ErrorCodeEnum.QUOTA_ADJUST_NEGATIVE);
            }
            if (newTotal.compareTo(sold.add(frozen)) < 0) {
                throw new BizException(ErrorCodeEnum.QUOTA_ADJUST_LESS_THAN_USED);
            }

            // 3. 更新
            quota.setTotalAmount(newTotal.setScale(2, RoundingMode.HALF_UP).toPlainString());
            quota.setUpdatedBy(String.valueOf(operatorId));
            quota.setUpdatedAt(ProductDateRangeUtils.nowStr());
            quotaMapper.updateById(quota);

            // 4. 变更日志
            quotaChangeLogService.log(quota.getIssueId(), quotaId, "调整额度",
                    total.toPlainString(), newTotal.toPlainString(), adjust.toPlainString(),
                    null, request.getRequestNo(), operatorId);

            return buildBalanceResp(quota);
        } catch (Exception e) {
            // 业务失败，删除幂等键，允许重试
            redis.delete(idemKey);
            throw e;
        }
    }

    /* ==================== 3.10.7 冻结额度（v2.1.0 改造，bizNo DB 唯一索引幂等） ==================== */

    @Override
    @Transactional(rollbackFor = Exception.class)
    public QuotaBalanceResp occupyQuota(Long quotaId, QuotaOccupyReq req, Long operatorId) {
        // 1. 幂等：先查 bizNo 是否存在（覆盖 99% 重复提交场景）
        AurumProductQuotaFreezeRecord existing = freezeRecordMapper.selectOne(
                new LambdaQueryWrapper<AurumProductQuotaFreezeRecord>()
                        .eq(AurumProductQuotaFreezeRecord::getQuotaId, String.valueOf(quotaId))
                        .eq(AurumProductQuotaFreezeRecord::getBizNo, req.getBizNo()));
        if (existing != null) {
            // 金额必须一致（否则视为 bizNo 冲突）
            BigDecimal existAmount = parseNonNegative(existing.getFreezeAmount(), "冻结金额");
            BigDecimal reqAmount = safeDecimal(req.getAmount());
            if (existAmount.compareTo(reqAmount) != 0) {
                throw new BizException(ErrorCodeEnum.QUOTA_BIZ_NO_CONFLICT);
            }
            // 幂等返回当前余额
            AurumProductQuota q = quotaMapper.selectById(quotaId);
            if (q == null) throw new BizException(ErrorCodeEnum.QUOTA_NOT_EXIST);
            return buildBalanceResp(q);
        }

        // 2. 行锁 quota
        AurumProductQuota quota = getExistsQuotaForUpdate(quotaId);
        BigDecimal total = parseNonNegative(quota.getTotalAmount(), "总额");
        BigDecimal sold = parseNonNegative(quota.getSoldAmount(), "已售额度");
        BigDecimal frozen = parseNonNegative(quota.getFrozenAmount(), "冻结额度");
        BigDecimal amount = parsePositive(req.getAmount(), "冻结金额");

        // 3. 额度校验
        if (sold.add(frozen).add(amount).compareTo(total) > 0) {
            throw new BizException(ErrorCodeEnum.QUOTA_OCCUPY_INSUFFICIENT);
        }

        // 4. 若带 allocId，联动分配冻结
        if (StringUtils.hasText(req.getAllocId())) {
            AurumProductQuotaAlloc alloc = allocMapper.selectById(Long.valueOf(req.getAllocId()));
            if (alloc == null) throw new BizException(ErrorCodeEnum.QUOTA_ALLOC_NOT_EXIST);
            BigDecimal allocTotal = parseNonNegative(alloc.getTotalAmount(), "分配总额度");
            BigDecimal allocSold = parseNonNegative(alloc.getSoldAmount(), "分配已售");
            BigDecimal allocFrozen = parseNonNegative(alloc.getFrozenAmount(), "分配冻结");
            if (allocSold.add(allocFrozen).add(amount).compareTo(allocTotal) > 0) {
                throw new BizException(ErrorCodeEnum.QUOTA_OCCUPY_INSUFFICIENT);
            }
            alloc.setFrozenAmount(allocFrozen.add(amount).setScale(2, RoundingMode.HALF_UP).toPlainString());
            alloc.setUpdatedBy(String.valueOf(operatorId));
            alloc.setUpdatedAt(ProductDateRangeUtils.nowStr());
            allocMapper.updateById(alloc);
        }

        // 5. 创建冻结记录（唯一索引冲突说明并发同 bizNo，抛 P09023）
        AurumProductQuotaFreezeRecord record = new AurumProductQuotaFreezeRecord();
        record.setQuotaId(String.valueOf(quotaId));
        record.setAllocId(req.getAllocId());
        record.setBizNo(req.getBizNo());
        record.setFreezeAmount(amount.toPlainString());
        record.setConfirmedAmount("0");
        record.setReleasedAmount("0");
        record.setStatus(STATUS_FROZEN);
        record.setReason(req.getReason());
        try {
            freezeRecordMapper.insert(record);
        } catch (DuplicateKeyException e) {
            throw new BizException(ErrorCodeEnum.QUOTA_BIZ_NO_CONFLICT);
        }

        // 6. 更新 quota.frozen_amount（增量）
        quota.setFrozenAmount(frozen.add(amount).setScale(2, RoundingMode.HALF_UP).toPlainString());
        quota.setUpdatedBy(String.valueOf(operatorId));
        quota.setUpdatedAt(ProductDateRangeUtils.nowStr());
        quotaMapper.updateById(quota);

        // 7. 变更日志（bizNo 记录，requestNo 为空）
        quotaChangeLogService.log(quota.getIssueId(), quotaId, "冻结额度",
                total.toPlainString(), total.toPlainString(), amount.toPlainString(),
                req.getBizNo(), null, operatorId);

        return buildBalanceResp(quota);
    }

        /* ==================== 3.10.8 释放冻结额度（v2.1.0 改造，bizNo + amount Redis 幂等） ==================== */

    @Override
    @Transactional(rollbackFor = Exception.class)
    public QuotaBalanceResp releaseQuota(Long quotaId, QuotaReleaseReq req, Long operatorId) {
        // 1. 幂等（bizNo + amount，允许同 bizNo 多次部分释放）
        String idemKey = IDEM_RELEASE + req.getBizNo() + ":" + req.getAmount();
        Boolean set = redis.opsForValue().setIfAbsent(idemKey, "1",
                Duration.ofSeconds(bizProps.getQuotaAdjustIdempotentTtl()));
        if (Boolean.FALSE.equals(set)) {
            AurumProductQuota q = quotaMapper.selectById(quotaId);
            if (q == null) throw new BizException(ErrorCodeEnum.QUOTA_NOT_EXIST);
            return buildBalanceResp(q);
        }

        try {
            // 2. 行锁 quota
            AurumProductQuota quota = getExistsQuotaForUpdate(quotaId);
            BigDecimal total = parseNonNegative(quota.getTotalAmount(), "总额");
            BigDecimal frozen = parseNonNegative(quota.getFrozenAmount(), "冻结额度");
            BigDecimal amount = parsePositive(req.getAmount(), "释放金额");

            // 3. 查冻结记录（按 bizNo）
            AurumProductQuotaFreezeRecord record = getFreezeRecordByBizNo(quotaId, req.getBizNo());
            if (STATUS_CLOSED.equals(record.getStatus())) {
                throw new BizException(ErrorCodeEnum.QUOTA_FREEZE_RECORD_CLOSED);
            }

            // 4. 剩余金额校验
            BigDecimal recFreeze = parseNonNegative(record.getFreezeAmount(), "冻结金额");
            BigDecimal recConfirmed = parseNonNegative(record.getConfirmedAmount(), "已确认金额");
            BigDecimal recReleased = parseNonNegative(record.getReleasedAmount(), "已释放金额");
            BigDecimal recRemaining = recFreeze.subtract(recConfirmed).subtract(recReleased);
            if (amount.compareTo(recRemaining) > 0) {
                throw new BizException(ErrorCodeEnum.QUOTA_OCCUPY_INSUFFICIENT);  // 金额超限复用 P09005
            }

            // 5. 更新冻结记录
            record.setReleasedAmount(recReleased.add(amount).setScale(2, RoundingMode.HALF_UP).toPlainString());
            record.setStatus(calculateStatus(recFreeze,
                    recConfirmed,
                    recReleased.add(amount)));
            record.setUpdatedBy(String.valueOf(operatorId));
            record.setUpdatedAt(ProductDateRangeUtils.nowStr());
            freezeRecordMapper.updateById(record);

            // 6. 更新 quota.frozen_amount（减）
            quota.setFrozenAmount(frozen.subtract(amount).setScale(2, RoundingMode.HALF_UP).toPlainString());
            quota.setUpdatedBy(String.valueOf(operatorId));
            quota.setUpdatedAt(ProductDateRangeUtils.nowStr());
            quotaMapper.updateById(quota);

            // 7. 若带 allocId，联动分配冻结减少
            if (StringUtils.hasText(record.getAllocId())) {
                AurumProductQuotaAlloc alloc = allocMapper.selectById(Long.valueOf(record.getAllocId()));
                if (alloc != null) {
                    BigDecimal allocFrozen = parseNonNegative(alloc.getFrozenAmount(), "分配冻结");
                    alloc.setFrozenAmount(allocFrozen.subtract(amount)
                            .setScale(2, RoundingMode.HALF_UP).toPlainString());
                    alloc.setUpdatedBy(String.valueOf(operatorId));
                    alloc.setUpdatedAt(ProductDateRangeUtils.nowStr());
                    allocMapper.updateById(alloc);
                }
            }

            // 8. 变更日志（负向：释放相当于退还）
            quotaChangeLogService.log(quota.getIssueId(), quotaId, "释放冻结额度",
                    total.toPlainString(), total.toPlainString(), amount.negate().toPlainString(),
                    req.getBizNo(), null, operatorId);

            return buildBalanceResp(quota);
        } catch (Exception e) {
            redis.delete(idemKey);
            throw e;
        }
    }

    /* ==================== 3.10.9 确认冻结占用（v2.1.0 改造，bizNo + amount Redis 幂等） ==================== */

    @Override
    @Transactional(rollbackFor = Exception.class)
    public QuotaBalanceResp confirmQuota(Long quotaId, QuotaConfirmReq req, Long operatorId) {
        // 1. 幂等（bizNo + amount，允许同 bizNo 多次部分确认）
        String idemKey = IDEM_CONFIRM + req.getBizNo() + ":" + req.getAmount();
        Boolean set = redis.opsForValue().setIfAbsent(idemKey, "1",
                Duration.ofSeconds(bizProps.getQuotaAdjustIdempotentTtl()));
        if (Boolean.FALSE.equals(set)) {
            AurumProductQuota q = quotaMapper.selectById(quotaId);
            if (q == null) throw new BizException(ErrorCodeEnum.QUOTA_NOT_EXIST);
            return buildBalanceResp(q);
        }

        try {
            // 2. 行锁 quota
            AurumProductQuota quota = getExistsQuotaForUpdate(quotaId);
            BigDecimal total = parseNonNegative(quota.getTotalAmount(), "总额");
            BigDecimal sold = parseNonNegative(quota.getSoldAmount(), "已售额度");
            BigDecimal frozen = parseNonNegative(quota.getFrozenAmount(), "冻结额度");
            BigDecimal amount = parsePositive(req.getAmount(), "确认金额");

            // 3. 查冻结记录（按 bizNo）
            AurumProductQuotaFreezeRecord record = getFreezeRecordByBizNo(quotaId, req.getBizNo());
            if (STATUS_CLOSED.equals(record.getStatus())) {
                throw new BizException(ErrorCodeEnum.QUOTA_FREEZE_RECORD_CLOSED);
            }

            // 4. 剩余金额校验
            BigDecimal recFreeze = parseNonNegative(record.getFreezeAmount(), "冻结金额");
            BigDecimal recConfirmed = parseNonNegative(record.getConfirmedAmount(), "已确认金额");
            BigDecimal recReleased = parseNonNegative(record.getReleasedAmount(), "已释放金额");
            BigDecimal recRemaining = recFreeze.subtract(recConfirmed).subtract(recReleased);
            if (amount.compareTo(recRemaining) > 0) {
                throw new BizException(ErrorCodeEnum.QUOTA_CONFIRM_OVER_FROZEN);  // P09008
            }

            // 5. quota 校验：已售 + 确认 ≤ 总额
            if (sold.add(amount).compareTo(total) > 0) {
                throw new BizException(ErrorCodeEnum.QUOTA_CONFIRM_INSUFFICIENT);  // P09006
            }

            // 6. 更新冻结记录
            record.setConfirmedAmount(recConfirmed.add(amount).setScale(2, RoundingMode.HALF_UP).toPlainString());
            record.setStatus(calculateStatus(recFreeze,
                    recConfirmed.add(amount),
                    recReleased));
            if (StringUtils.hasText(req.getSaleOrderNo())) {
                record.setSaleOrderNo(req.getSaleOrderNo());
            }
            record.setUpdatedBy(String.valueOf(operatorId));
            record.setUpdatedAt(ProductDateRangeUtils.nowStr());
            freezeRecordMapper.updateById(record);

            // 7. 更新 quota：frozen -amount，sold +amount（冻结转已售）
            quota.setFrozenAmount(frozen.subtract(amount).setScale(2, RoundingMode.HALF_UP).toPlainString());
            quota.setSoldAmount(sold.add(amount).setScale(2, RoundingMode.HALF_UP).toPlainString());
            quota.setUpdatedBy(String.valueOf(operatorId));
            quota.setUpdatedAt(ProductDateRangeUtils.nowStr());
            quotaMapper.updateById(quota);

            // 8. 若带 allocId，联动分配 frozen -amount, sold +amount
            if (StringUtils.hasText(record.getAllocId())) {
                AurumProductQuotaAlloc alloc = allocMapper.selectById(Long.valueOf(record.getAllocId()));
                if (alloc != null) {
                    BigDecimal allocSold = parseNonNegative(alloc.getSoldAmount(), "分配已售");
                    BigDecimal allocFrozen = parseNonNegative(alloc.getFrozenAmount(), "分配冻结");
                    alloc.setFrozenAmount(allocFrozen.subtract(amount)
                            .setScale(2, RoundingMode.HALF_UP).toPlainString());
                    alloc.setSoldAmount(allocSold.add(amount)
                            .setScale(2, RoundingMode.HALF_UP).toPlainString());
                    alloc.setUpdatedBy(String.valueOf(operatorId));
                    alloc.setUpdatedAt(ProductDateRangeUtils.nowStr());
                    allocMapper.updateById(alloc);
                }
            }

            // 9. 变更日志
            quotaChangeLogService.log(quota.getIssueId(), quotaId, "冻结转已售",
                    total.toPlainString(), total.toPlainString(), amount.toPlainString(),
                    req.getBizNo(), null, operatorId);

            return buildBalanceResp(quota);
        } catch (Exception e) {
            redis.delete(idemKey);
            throw e;
        }
    }

    /* ==================== 3.10.5 批量更新额度分配（保持不变） ==================== */

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateAllocs(Long quotaId, QuotaAllocUpdateRequest request, Long operatorId) {
        AurumProductQuota quota = quotaMapper.selectByIdForUpdate(quotaId);
        if (quota == null) throw new BizException(ErrorCodeEnum.QUOTA_NOT_EXIST);

        BigDecimal total = parseNonNegative(quota.getTotalAmount(), "总额");

        BigDecimal sum = BigDecimal.ZERO;
        for (QuotaAllocUpdateRequest.AllocItem item : request.getAllocs()) {
            sum = sum.add(parseNonNegative(item.getTotalAmount(), "分配额度"));
        }
        if (sum.compareTo(total) > 0) throw new BizException(ErrorCodeEnum.QUOTA_ALLOC_SUM_EXCEED);

        String now = ProductDateRangeUtils.nowStr();
        String opId = String.valueOf(operatorId);
        String issueId = quota.getIssueId();

        List<AurumProductQuotaAlloc> existing = allocMapper.selectList(
                new LambdaQueryWrapper<AurumProductQuotaAlloc>()
                        .eq(AurumProductQuotaAlloc::getQuotaId, String.valueOf(quotaId)));
        Map<String, AurumProductQuotaAlloc> existingMap = new HashMap<>();
        for (AurumProductQuotaAlloc a : existing) {
            existingMap.put(buildKey(a.getAllocType(), a.getAllocTargetCode()), a);
        }

        Set<String> seenKeys = new HashSet<>();
        for (QuotaAllocUpdateRequest.AllocItem item : request.getAllocs()) {
            String key = buildKey(item.getAllocType(), item.getAllocTargetCode());
            if (!seenKeys.add(key)) {
                throw new BizException(ErrorCodeEnum.QUOTA_ALLOC_DUPLICATE,
                        item.getAllocType() + "/" + item.getAllocTargetCode());
            }
            BigDecimal newTotal = parseNonNegative(item.getTotalAmount(), "分配额度");
            AurumProductQuotaAlloc exists = existingMap.get(key);

            if (exists == null) {
                AurumProductQuotaAlloc alloc = new AurumProductQuotaAlloc();
                alloc.setIssueId(issueId);
                alloc.setQuotaId(String.valueOf(quotaId));
                alloc.setAllocType(item.getAllocType());
                alloc.setAllocTargetCode(item.getAllocTargetCode());
                alloc.setAllocTargetName(item.getAllocTargetName());
                alloc.setTotalAmount(newTotal.toPlainString());
                alloc.setSoldAmount("0");
                alloc.setFrozenAmount("0");
                alloc.setCreatedBy(opId);
                alloc.setCreatedAt(now);
                alloc.setDeletedFlag(ProductConstants.LOGIC_NOT_DELETED_STR);
                allocMapper.insert(alloc);
            } else {
                BigDecimal sold = parseNonNegative(exists.getSoldAmount(), "已售额度");
                BigDecimal frozen = parseNonNegative(exists.getFrozenAmount(), "冻结额度");
                if (newTotal.compareTo(sold.add(frozen)) < 0) {
                    throw new BizException(ErrorCodeEnum.QUOTA_ALLOC_LESS_THAN_USED,
                            item.getAllocType() + "/" + item.getAllocTargetCode());
                }
                exists.setAllocTargetName(item.getAllocTargetName());
                exists.setTotalAmount(newTotal.toPlainString());
                exists.setUpdatedBy(opId);
                exists.setUpdatedAt(now);
                allocMapper.updateById(exists);
            }
        }

        for (Map.Entry<String, AurumProductQuotaAlloc> e : existingMap.entrySet()) {
            if (seenKeys.contains(e.getKey())) continue;
            AurumProductQuotaAlloc alloc = e.getValue();
            BigDecimal sold = parseNonNegative(alloc.getSoldAmount(), "已售额度");
            BigDecimal frozen = parseNonNegative(alloc.getFrozenAmount(), "冻结额度");
            if (sold.signum() > 0 || frozen.signum() > 0) {
                throw new BizException(ErrorCodeEnum.QUOTA_ALLOC_CANNOT_DELETE, alloc.getAllocTargetCode());
            }
            allocMapper.deleteById(alloc.getId());
        }

        quotaChangeLogService.log(issueId, quotaId, "更新额度分配",
                total.toPlainString(), total.toPlainString(), sum.toPlainString(),
                null, null, operatorId);
    }

    /* ==================== v2.1.0 新增：查询未关闭冻结记录 ==================== */

    @Override
    public List<FreezeRecordVO> listFreezeRecords(Long quotaId) {
        AurumProductQuota quota = quotaMapper.selectById(quotaId);
        if (quota == null) throw new BizException(ErrorCodeEnum.QUOTA_NOT_EXIST);

        List<AurumProductQuotaFreezeRecord> records = freezeRecordMapper.selectList(
                new LambdaQueryWrapper<AurumProductQuotaFreezeRecord>()
                        .eq(AurumProductQuotaFreezeRecord::getQuotaId, String.valueOf(quotaId))
                        .ne(AurumProductQuotaFreezeRecord::getStatus, STATUS_CLOSED)
                        .orderByDesc(AurumProductQuotaFreezeRecord::getCreatedAt));

        List<FreezeRecordVO> result = new ArrayList<>(records.size());
        for (AurumProductQuotaFreezeRecord r : records) {
            result.add(FreezeRecordVO.of(r));
        }
        return result;
    }

    // ==================== 私有工具 ====================

    /**
     * 计算冻结记录状态：FROZEN / PARTIAL / CLOSED。
     *
     * <p>规则：</p>
     * <ul>
     *   <li>confirmed + released == 0 → FROZEN</li>
     *   <li>0 < confirmed + released < freeze → PARTIAL</li>
     *   <li>confirmed + released ≥ freeze → CLOSED</li>
     * </ul>
     */
    private String calculateStatus(BigDecimal freezeAmount, BigDecimal confirmedAmount, BigDecimal releasedAmount) {
        BigDecimal processed = confirmedAmount.add(releasedAmount);
        if (processed.signum() == 0) return STATUS_FROZEN;
        if (processed.compareTo(freezeAmount) >= 0) return STATUS_CLOSED;
        return STATUS_PARTIAL;
    }

    /** 按 quotaId + bizNo 查冻结记录；不存在抛 P09021 */
    private AurumProductQuotaFreezeRecord getFreezeRecordByBizNo(Long quotaId, String bizNo) {
        AurumProductQuotaFreezeRecord record = freezeRecordMapper.selectOne(
                new LambdaQueryWrapper<AurumProductQuotaFreezeRecord>()
                        .eq(AurumProductQuotaFreezeRecord::getQuotaId, String.valueOf(quotaId))
                        .eq(AurumProductQuotaFreezeRecord::getBizNo, bizNo));
        if (record == null) {
            throw new BizException(ErrorCodeEnum.QUOTA_FREEZE_RECORD_NOT_EXIST);
        }
        return record;
    }

    /** 构建 QuotaVO（含 remaining + warning） */
    private QuotaVO buildVo(AurumProductQuota quota, List<AurumProductQuotaAlloc> allocs) {
        BigDecimal total = parseNonNegative(quota.getTotalAmount(), "总额");
        BigDecimal sold = parseNonNegative(quota.getSoldAmount(), "已售额度");
        BigDecimal frozen = parseNonNegative(quota.getFrozenAmount(), "冻结额度");
        BigDecimal remaining = total.subtract(sold).subtract(frozen).setScale(2, RoundingMode.HALF_UP);

        int threshold = parseThreshold(quota.getWarnThreshold());
        boolean warn = false;
        if (total.signum() > 0) {
            BigDecimal remainPercent = remaining.multiply(BigDecimal.valueOf(100))
                    .divide(total, 2, RoundingMode.HALF_UP);
            warn = remainPercent.compareTo(BigDecimal.valueOf(threshold)) <= 0;
        }

        QuotaVO vo = new QuotaVO();
        vo.setQuota(quota);
        vo.setAllocs(allocs);
        vo.setRemainingAmount(remaining.toPlainString());
        vo.setWarning(warn ? BoolStrEnum.TRUE.getCode() : BoolStrEnum.FALSE.getCode());
        return vo;
    }

    /** 构建 QuotaBalanceResp（四操作统一返回） */
    private QuotaBalanceResp buildBalanceResp(AurumProductQuota quota) {
        BigDecimal total = parseNonNegative(quota.getTotalAmount(), "总额");
        BigDecimal sold = parseNonNegative(quota.getSoldAmount(), "已售额度");
        BigDecimal frozen = parseNonNegative(quota.getFrozenAmount(), "冻结额度");
        BigDecimal remaining = total.subtract(sold).subtract(frozen).setScale(2, RoundingMode.HALF_UP);
        return QuotaBalanceResp.of(
                String.valueOf(quota.getId()),
                total.toPlainString(),
                sold.toPlainString(),
                frozen.toPlainString(),
                remaining.toPlainString());
    }

    /** 校验分配明细合计 ≤ 总额 */
    private void validateAllocs(List<QuotaSaveRequest.AllocItem> allocs, BigDecimal totalAmount) {
        if (CollectionUtils.isEmpty(allocs)) return;
        BigDecimal sum = BigDecimal.ZERO;
        for (QuotaSaveRequest.AllocItem item : allocs) {
            sum = sum.add(parseNonNegative(item.getTotalAmount(), "分配额度"));
        }
        if (sum.compareTo(totalAmount) > 0) throw new BizException(ErrorCodeEnum.QUOTA_ALLOC_SUM_EXCEED);
    }

    /** 行锁读 quota；不存在抛 P09001 */
    private AurumProductQuota getExistsQuotaForUpdate(Long quotaId) {
        AurumProductQuota quota = quotaMapper.selectByIdForUpdate(quotaId);
        if (quota == null) throw new BizException(ErrorCodeEnum.QUOTA_NOT_EXIST);
        return quota;
    }

    /** 键：allocType|allocTargetCode */
    private String buildKey(String allocType, String allocTargetCode) {
        return (allocType == null ? "" : allocType) + "|" + (allocTargetCode == null ? "" : allocTargetCode);
    }

    /** 严格解析金额（保留 2 位小数）；非法数字抛 P09012 */
    private BigDecimal parseAmount(String value, String field) {
        if (!StringUtils.hasText(value)) throw new BizException(ErrorCodeEnum.QUOTA_FIELD_EMPTY, field);
        try {
            return new BigDecimal(value).setScale(2, RoundingMode.HALF_UP);
        } catch (NumberFormatException e) {
            throw new BizException(ErrorCodeEnum.QUOTA_FIELD_INVALID, field);
        }
    }

    /** 严格解析金额（> 0）；非法 / ≤ 0 抛 P09013 */
    private BigDecimal parsePositive(String value, String field) {
        BigDecimal d = parseAmount(value, field);
        if (d.signum() <= 0) throw new BizException(ErrorCodeEnum.QUOTA_FIELD_MUST_POSITIVE, field);
        return d;
    }

    /** 宽松解析金额（null → 0）；< 0 抛 P09014 */
    private BigDecimal parseNonNegative(String value, String field) {
        if (!StringUtils.hasText(value)) return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal d = parseAmount(value, field);
        if (d.signum() < 0) throw new BizException(ErrorCodeEnum.QUOTA_FIELD_NEGATIVE, field);
        return d;
    }

    /** 宽松解析金额（null / 非法 → 0，不抛异常） */
    private BigDecimal safeDecimal(String value) {
        if (!StringUtils.hasText(value)) return BigDecimal.ZERO;
        try { return new BigDecimal(value.trim()); } catch (Exception e) { return BigDecimal.ZERO; }
    }

    /** 解析预警阈值（0~100）；null 走默认 */
    private int parseThreshold(String value) {
        if (!StringUtils.hasText(value)) {
            return bizProps.getQuotaWarnThresholdDefault();
        }
        try {
            int t = Integer.parseInt(value.trim());
            if (t < 0 || t > 100) throw new BizException(ErrorCodeEnum.QUOTA_THRESHOLD_RANGE);
            return t;
        } catch (NumberFormatException e) {
            throw new BizException(ErrorCodeEnum.QUOTA_THRESHOLD_INVALID);
        }
    }
}
