package com.target.ufs.product.service.v2.action.handler;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.target.ufs.product.common.enums.AuditOperationTypeEnum;
import com.target.ufs.product.common.enums.ErrorCodeEnum;
import com.target.ufs.product.common.enums.LifecycleEventTypeEnum;
import com.target.ufs.product.common.enums.ProductActionCodeEnum;
import com.target.ufs.product.common.exception.V2BizException;
import com.target.ufs.product.entity.product.AurumProduct;
import com.target.ufs.product.entity.quota.AurumProductQuota;
import com.target.ufs.product.entity.quota.AurumProductQuotaAlloc;
import com.target.ufs.product.entity.quota.AurumProductQuotaFreezeRecord;
import com.target.ufs.product.mapper.quota.AurumProductQuotaAllocMapper;
import com.target.ufs.product.mapper.quota.AurumProductQuotaFreezeRecordMapper;
import com.target.ufs.product.mapper.quota.AurumProductQuotaMapper;
import com.target.ufs.product.service.v2.action.AbstractActionHandler;
import com.target.ufs.product.service.v2.action.ActionRequest;
import com.target.ufs.product.service.v2.action.ActionResponse;
import com.target.ufs.product.service.v2.action.ActionSupport;
import com.target.ufs.product.service.v2.guard.GuardContext;
import com.target.ufs.product.service.v2.support.LifecycleEventWriter;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Map;

/**
 * T13 / T17：额度四动作 Handler（adjust / occupy / release / confirm）。
 *
 * <p>额度唯一真源 {@code aurum_product_quota}；冻结流水用于 occupy→release/confirm 闭环。</p>
 */
public final class QuotaActionHandlers {

    private QuotaActionHandlers() {
    }

    // ==================== 19. adjust-quota ====================

    @Component
    public static class AdjustQuotaHandler extends AbstractActionHandler {
        private final AurumProductQuotaMapper quotaMapper;

        public AdjustQuotaHandler(ActionSupport support, AurumProductQuotaMapper quotaMapper) {
            super(support);
            this.quotaMapper = quotaMapper;
        }

        @Override
        public ProductActionCodeEnum action() {
            return ProductActionCodeEnum.ADJUST_QUOTA;
        }

        @Override
        public ActionResponse handle(ActionRequest req) {
            AurumProduct p = s.load(req.getProductId());
            s.assertVersion(req.getExpectedVersion(), p);
            GuardContext ctx = s.context(p);
            s.requireAllowed(action(), ctx, p);

            BigDecimal amount = s.decimal(req, "amount");
            if (amount == null || amount.signum() < 0) {
                throw new V2BizException(ErrorCodeEnum.PARAM_INVALID_V2,
                        s.fieldErrors("amount", "MUST_POSITIVE"));
            }
            String changeType = s.required(req, "changeType").toUpperCase();
            s.required(req, "reason");

            AurumProductQuota quota = productQuota(quotaMapper, p);
            BigDecimal sold = s.num(quota.getSoldAmount());
            BigDecimal frozen = s.num(quota.getFrozenAmount());
            BigDecimal total = switch (changeType) {
                case "INCREASE" -> s.num(quota.getTotalAmount()).add(amount);
                case "DECREASE" -> s.num(quota.getTotalAmount()).subtract(amount);
                case "SET" -> amount;
                default -> throw new V2BizException(ErrorCodeEnum.PARAM_INVALID_V2,
                        s.fieldErrors("changeType", "INVALID"));
            };
            if (total.signum() < 0) {
                throw new V2BizException(ErrorCodeEnum.QUOTA_ADJUST_NEGATIVE);
            }
            if (total.compareTo(sold.add(frozen)) < 0) {
                throw new V2BizException(ErrorCodeEnum.QUOTA_TOTAL_LESS_THAN_USED);
            }

            LifecycleEventWriter.Snapshot from = LifecycleEventWriter.Snapshot.of(p);
            String oldTotal = quota.getTotalAmount();
            quota.setTotalAmount(s.money(total));
            quota.setAvailableAmount(s.money(total.subtract(sold).subtract(frozen)));
            quotaMapper.updateById(quota);

            s.touch(p);
            s.cas(p);
            String eventId = s.event(p, from, LifecycleEventTypeEnum.QUOTA_ADJUSTED,
                    "额度调整", s.money(total));
            s.audit(action(), AuditOperationTypeEnum.QUOTA_ADJUST, p,
                    "额度调整", oldTotal, quota.getTotalAmount());

            ActionResponse resp = s.response(p);
            resp.setEventId(eventId);
            return resp;
        }
    }

    // ==================== 20. occupy-quota ====================

    @Component
    public static class OccupyQuotaHandler extends AbstractActionHandler {
        private final AurumProductQuotaMapper quotaMapper;
        private final AurumProductQuotaAllocMapper allocMapper;
        private final AurumProductQuotaFreezeRecordMapper freezeMapper;

        public OccupyQuotaHandler(ActionSupport support,
                                  AurumProductQuotaMapper quotaMapper,
                                  AurumProductQuotaAllocMapper allocMapper,
                                  AurumProductQuotaFreezeRecordMapper freezeMapper) {
            super(support);
            this.quotaMapper = quotaMapper;
            this.allocMapper = allocMapper;
            this.freezeMapper = freezeMapper;
        }

        @Override
        public ProductActionCodeEnum action() {
            return ProductActionCodeEnum.OCCUPY_QUOTA;
        }

        @Override
        public ActionResponse handle(ActionRequest req) {
            AurumProduct p = s.load(req.getProductId());
            s.assertVersion(req.getExpectedVersion(), p);
            GuardContext ctx = s.context(p);
            s.requireAllowed(action(), ctx, p);

            BigDecimal amount = s.decimal(req, "amount");
            if (amount == null || amount.signum() <= 0) {
                throw new V2BizException(ErrorCodeEnum.PARAM_INVALID_V2,
                        s.fieldErrors("amount", "MUST_POSITIVE"));
            }
            String channelCode = s.required(req, "channelCode");
            String bizRef = s.required(req, "bizRef");

            AurumProductQuota quota = productQuota(quotaMapper, p);
            AurumProductQuotaFreezeRecord existing = freezeMapper.selectOne(
                    Wrappers.<AurumProductQuotaFreezeRecord>lambdaQuery()
                            .eq(AurumProductQuotaFreezeRecord::getQuotaId, String.valueOf(quota.getId()))
                            .eq(AurumProductQuotaFreezeRecord::getBizNo, bizRef)
                            .last("limit 1"));
            if (existing != null) {
                if (s.num(existing.getFreezeAmount()).compareTo(amount) != 0) {
                    throw new V2BizException(ErrorCodeEnum.QUOTA_BIZ_NO_CONFLICT);
                }
                ActionResponse replay = s.response(p);
                replay.setEventId(null);
                return replay;
            }

            BigDecimal available = quota.getAvailableAmount() == null
                    ? s.num(quota.getTotalAmount()).subtract(s.num(quota.getSoldAmount()))
                    .subtract(s.num(quota.getFrozenAmount()))
                    : s.num(quota.getAvailableAmount());
            if (available.compareTo(amount) < 0) {
                throw new V2BizException(ErrorCodeEnum.QUOTA_OCCUPY_INSUFFICIENT);
            }

            LifecycleEventWriter.Snapshot from = LifecycleEventWriter.Snapshot.of(p);
            quota.setFrozenAmount(s.money(s.num(quota.getFrozenAmount()).add(amount)));
            quota.setAvailableAmount(s.money(available.subtract(amount)));
            quotaMapper.updateById(quota);

            AurumProductQuotaFreezeRecord record = new AurumProductQuotaFreezeRecord();
            record.setQuotaId(String.valueOf(quota.getId()));
            record.setBizNo(bizRef);
            record.setFreezeAmount(s.money(amount));
            record.setConfirmedAmount("0.00");
            record.setReleasedAmount("0.00");
            record.setStatus("FROZEN");
            record.setOperateType("OCCUPY");
            record.setBizType(channelCode);
            freezeMapper.insert(record);

            allocFrozen(quota, channelCode, amount);

            s.touch(p);
            s.cas(p);
            String eventId = s.event(p, from, LifecycleEventTypeEnum.QUOTA_OCCUPIED,
                    "额度占用", bizRef);
            s.audit(action(), AuditOperationTypeEnum.QUOTA_OCCUPY, p,
                    "额度占用", null, s.money(amount));

            ActionResponse resp = s.response(p);
            resp.setEventId(eventId);
            return resp;
        }

        private void allocFrozen(AurumProductQuota quota, String channelCode, BigDecimal amount) {
            AurumProductQuotaAlloc alloc = allocMapper.selectOne(
                    Wrappers.<AurumProductQuotaAlloc>lambdaQuery()
                            .eq(AurumProductQuotaAlloc::getQuotaId, String.valueOf(quota.getId()))
                            .eq(AurumProductQuotaAlloc::getAllocTargetCode, channelCode)
                            .last("limit 1"));
            if (alloc == null) {
                return;
            }
            alloc.setFrozenAmount(s.money(s.num(alloc.getFrozenAmount()).add(amount)));
            allocMapper.updateById(alloc);
        }
    }

    // ==================== 21. release-quota ====================

    @Component
    public static class ReleaseQuotaHandler extends AbstractActionHandler {
        private final AurumProductQuotaMapper quotaMapper;
        private final AurumProductQuotaFreezeRecordMapper freezeMapper;

        public ReleaseQuotaHandler(ActionSupport support,
                                   AurumProductQuotaMapper quotaMapper,
                                   AurumProductQuotaFreezeRecordMapper freezeMapper) {
            super(support);
            this.quotaMapper = quotaMapper;
            this.freezeMapper = freezeMapper;
        }

        @Override
        public ProductActionCodeEnum action() {
            return ProductActionCodeEnum.RELEASE_QUOTA;
        }

        @Override
        public ActionResponse handle(ActionRequest req) {
            AurumProduct p = s.load(req.getProductId());
            s.assertVersion(req.getExpectedVersion(), p);
            GuardContext ctx = s.context(p);
            s.requireAllowed(action(), ctx, p);

            AurumProductQuotaFreezeRecord record = freezeRecord(freezeMapper, s.required(req, "freezeRecordId"));
            if ("CLOSED".equals(record.getStatus())) {
                throw new V2BizException(ErrorCodeEnum.QUOTA_FREEZE_RECORD_CLOSED);
            }
            BigDecimal remaining = remaining(record);
            BigDecimal amount = s.decimal(req, "amount");
            if (amount == null) {
                amount = remaining;
            }
            if (amount.signum() <= 0 || amount.compareTo(remaining) > 0) {
                throw new V2BizException(ErrorCodeEnum.QUOTA_RELEASE_OVER_FROZEN);
            }

            LifecycleEventWriter.Snapshot from = LifecycleEventWriter.Snapshot.of(p);
            record.setReleasedAmount(s.money(s.num(record.getReleasedAmount()).add(amount)));
            record.setStatus(settleStatus(record));
            freezeMapper.updateById(record);

            AurumProductQuota quota = quotaMapper.selectById(record.getQuotaId());
            if (quota != null) {
                BigDecimal base = quota.getAvailableAmount() == null
                        ? s.num(quota.getTotalAmount()).subtract(s.num(quota.getSoldAmount()))
                        .subtract(s.num(quota.getFrozenAmount()))
                        : s.num(quota.getAvailableAmount());
                quota.setFrozenAmount(s.money(s.num(quota.getFrozenAmount()).subtract(amount)));
                quota.setAvailableAmount(s.money(base.add(amount)));
                quotaMapper.updateById(quota);
            }

            s.touch(p);
            s.cas(p);
            String eventId = s.event(p, from, LifecycleEventTypeEnum.QUOTA_RELEASED,
                    "额度释放", record.getBizNo());
            s.audit(action(), AuditOperationTypeEnum.QUOTA_RELEASE, p,
                    "额度释放", null, s.money(amount));

            ActionResponse resp = s.response(p);
            resp.setEventId(eventId);
            return resp;
        }
    }

    // ==================== 22. confirm-quota ====================

    @Component
    public static class ConfirmQuotaHandler extends AbstractActionHandler {
        private final AurumProductQuotaMapper quotaMapper;
        private final AurumProductQuotaFreezeRecordMapper freezeMapper;

        public ConfirmQuotaHandler(ActionSupport support,
                                   AurumProductQuotaMapper quotaMapper,
                                   AurumProductQuotaFreezeRecordMapper freezeMapper) {
            super(support);
            this.quotaMapper = quotaMapper;
            this.freezeMapper = freezeMapper;
        }

        @Override
        public ProductActionCodeEnum action() {
            return ProductActionCodeEnum.CONFIRM_QUOTA;
        }

        @Override
        public ActionResponse handle(ActionRequest req) {
            AurumProduct p = s.load(req.getProductId());
            s.assertVersion(req.getExpectedVersion(), p);
            GuardContext ctx = s.context(p);
            s.requireAllowed(action(), ctx, p);

            AurumProductQuotaFreezeRecord record = freezeRecord(freezeMapper, s.required(req, "freezeRecordId"));
            if ("CLOSED".equals(record.getStatus())) {
                throw new V2BizException(ErrorCodeEnum.QUOTA_FREEZE_RECORD_CLOSED);
            }
            BigDecimal remaining = remaining(record);
            BigDecimal amount = s.decimal(req, "amount");
            if (amount == null) {
                amount = remaining;
            }
            if (amount.signum() <= 0 || amount.compareTo(remaining) > 0) {
                throw new V2BizException(ErrorCodeEnum.QUOTA_CONFIRM_OVER_FROZEN);
            }

            LifecycleEventWriter.Snapshot from = LifecycleEventWriter.Snapshot.of(p);
            record.setConfirmedAmount(s.money(s.num(record.getConfirmedAmount()).add(amount)));
            record.setStatus(settleStatus(record));
            freezeMapper.updateById(record);

            AurumProductQuota quota = quotaMapper.selectById(record.getQuotaId());
            if (quota != null) {
                quota.setFrozenAmount(s.money(s.num(quota.getFrozenAmount()).subtract(amount)));
                quota.setSoldAmount(s.money(s.num(quota.getSoldAmount()).add(amount)));
                quota.setAvailableAmount(s.money(s.num(quota.getTotalAmount())
                        .subtract(s.num(quota.getSoldAmount()))
                        .subtract(s.num(quota.getFrozenAmount()))));
                quotaMapper.updateById(quota);
            }

            s.touch(p);
            s.cas(p);
            String eventId = s.event(p, from, LifecycleEventTypeEnum.QUOTA_CONFIRMED,
                    "额度确认", record.getBizNo());
            s.audit(action(), AuditOperationTypeEnum.QUOTA_CONFIRM, p,
                    "额度确认", null, s.money(amount));

            ActionResponse resp = s.response(p);
            resp.setEventId(eventId);
            return resp;
        }
    }

    // ==================== 共用 ====================

    static AurumProductQuota productQuota(AurumProductQuotaMapper mapper, AurumProduct p) {
        AurumProductQuota quota = mapper.selectOne(Wrappers.<AurumProductQuota>lambdaQuery()
                .eq(AurumProductQuota::getProductId, p.getProductCode())
                .isNull(AurumProductQuota::getIssueId)
                .last("limit 1"));
        if (quota == null) {
            quota = new AurumProductQuota();
            quota.setProductId(p.getProductCode());
            quota.setQuotaControl("TRUE");
            quota.setTotalAmount("0.00");
            quota.setSoldAmount("0.00");
            quota.setFrozenAmount("0.00");
            quota.setAvailableAmount("0.00");
            mapper.insert(quota);
        }
        return quota;
    }

    static AurumProductQuotaFreezeRecord freezeRecord(AurumProductQuotaFreezeRecordMapper mapper, String id) {
        AurumProductQuotaFreezeRecord record = mapper.selectById(id);
        if (record == null) {
            throw new V2BizException(ErrorCodeEnum.QUOTA_FREEZE_RECORD_NOT_EXIST);
        }
        return record;
    }

    static BigDecimal remaining(AurumProductQuotaFreezeRecord record) {
        return new BigDecimal(record.getFreezeAmount() == null ? "0" : record.getFreezeAmount())
                .subtract(new BigDecimal(record.getConfirmedAmount() == null ? "0" : record.getConfirmedAmount()))
                .subtract(new BigDecimal(record.getReleasedAmount() == null ? "0" : record.getReleasedAmount()));
    }

    static String settleStatus(AurumProductQuotaFreezeRecord record) {
        BigDecimal freeze = new BigDecimal(record.getFreezeAmount() == null ? "0" : record.getFreezeAmount());
        BigDecimal settled = new BigDecimal(record.getConfirmedAmount() == null ? "0" : record.getConfirmedAmount())
                .add(new BigDecimal(record.getReleasedAmount() == null ? "0" : record.getReleasedAmount()));
        return settled.compareTo(freeze) >= 0 ? "CLOSED" : "PARTIAL";
    }

    /** 供单测：冻结剩余额与结清状态。 */
    public static Map<String, String> settlePreview(String freeze, String confirmed, String released) {
        AurumProductQuotaFreezeRecord r = new AurumProductQuotaFreezeRecord();
        r.setFreezeAmount(freeze);
        r.setConfirmedAmount(confirmed);
        r.setReleasedAmount(released);
        return Map.of("remaining", remaining(r).setScale(2, java.math.RoundingMode.HALF_UP).toPlainString(),
                "status", settleStatus(r));
    }
}
