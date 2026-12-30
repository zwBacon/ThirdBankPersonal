package com.target.ydbank.product.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import com.target.ydbank.iam.core.IdempotentUtil;
import com.target.ydbank.product.dto.ChannelConfigDTO;
import com.target.ydbank.product.dto.ChannelPublishDTO;
import com.target.ydbank.product.dto.ProductChannelVO;
import com.target.ydbank.product.dto.SaleOrgSaveDTO;
import com.target.ydbank.product.dto.SaleOrgVO;
import com.target.ydbank.product.dto.ShelfPlanCreateDTO;
import com.target.ydbank.product.dto.ShelfPlanVO;
import com.target.ydbank.product.dto.ShelfRecordQueryDTO;
import com.target.ydbank.product.dto.ShelfRecordVO;
import com.target.ydbank.product.dto.ShelfStatusVO;
import com.target.ydbank.product.entity.PrdProduct;
import com.target.ydbank.product.entity.PrdProductChannel;
import com.target.ydbank.product.entity.PrdProductSaleOrg;
import com.target.ydbank.product.entity.PrdProductShelfLog;
import com.target.ydbank.product.entity.PrdProductShelfPlan;
import com.target.ydbank.product.enums.ProductStatus;
import com.target.ydbank.product.enums.PublishStatus;
import com.target.ydbank.product.enums.ShelfOperateType;
import com.target.ydbank.product.enums.ShelfPlanAction;
import com.target.ydbank.product.enums.ShelfPlanStatus;
import com.target.ydbank.product.enums.ShelfStatus;
import com.target.ydbank.product.mapper.PrdProductChannelMapper;
import com.target.ydbank.product.mapper.PrdProductMapper;
import com.target.ydbank.product.mapper.PrdProductSaleOrgMapper;
import com.target.ydbank.product.mapper.PrdProductShelfLogMapper;
import com.target.ydbank.product.mapper.PrdProductShelfPlanMapper;
import com.target.ydbank.product.support.ProductAuditLogger;
import com.target.ydbank.product.support.UserContextHolder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * 上下架管理实现。
 * <p>
 * 依据《产品中心》11.8 与《附录 C》：仅发行审批通过的产品可上架（R-033），
 * 上架前校验渠道发布、可售机构与发行日期；下架只置状态与渠道下线，不影响存量持有；
 * 状态流转使用条件更新（R-034），写操作携带幂等键（R-035），全程写审计日志。
 */
@Service
public class ShelfServiceImpl implements ShelfService {

    /** 上架幂等业务类型 */
    private static final String BIZ_TYPE_SHELF = "PRODUCT_SHELF_ON";

    /** 下架幂等业务类型 */
    private static final String BIZ_TYPE_UNSHELF = "PRODUCT_SHELF_OFF";

    /** 渠道配置幂等业务类型 */
    private static final String BIZ_TYPE_CHANNEL_SAVE = "PRODUCT_CHANNEL_SAVE";

    /** 渠道发布幂等业务类型 */
    private static final String BIZ_TYPE_CHANNEL_PUBLISH = "PRODUCT_CHANNEL_PUBLISH";

    /** 渠道下线幂等业务类型 */
    private static final String BIZ_TYPE_CHANNEL_OFFLINE = "PRODUCT_CHANNEL_OFFLINE";

    /** 可售机构保存幂等业务类型 */
    private static final String BIZ_TYPE_SALE_ORG_SAVE = "PRODUCT_SALE_ORG_SAVE";

    /** 定时计划创建幂等业务类型 */
    private static final String BIZ_TYPE_PLAN_CREATE = "PRODUCT_SHELF_PLAN_CREATE";

    /** 定时计划取消幂等业务类型 */
    private static final String BIZ_TYPE_PLAN_CANCEL = "PRODUCT_SHELF_PLAN_CANCEL";

    /** 失败原因最大长度 */
    private static final int MAX_FAIL_REASON = 500;

    private static final Logger log = LoggerFactory.getLogger(ShelfServiceImpl.class);

    private final PrdProductMapper prdProductMapper;

    private final PrdProductChannelMapper prdProductChannelMapper;

    private final PrdProductSaleOrgMapper prdProductSaleOrgMapper;

    private final PrdProductShelfLogMapper prdProductShelfLogMapper;

    private final PrdProductShelfPlanMapper prdProductShelfPlanMapper;

    private final ProductAuditLogger productAuditLogger;

    private final StringRedisTemplate redisTemplate;

    public ShelfServiceImpl(PrdProductMapper prdProductMapper, PrdProductChannelMapper prdProductChannelMapper,
                            PrdProductSaleOrgMapper prdProductSaleOrgMapper,
                            PrdProductShelfLogMapper prdProductShelfLogMapper,
                            PrdProductShelfPlanMapper prdProductShelfPlanMapper,
                            ProductAuditLogger productAuditLogger, StringRedisTemplate redisTemplate) {
        this.prdProductMapper = prdProductMapper;
        this.prdProductChannelMapper = prdProductChannelMapper;
        this.prdProductSaleOrgMapper = prdProductSaleOrgMapper;
        this.prdProductShelfLogMapper = prdProductShelfLogMapper;
        this.prdProductShelfPlanMapper = prdProductShelfPlanMapper;
        this.productAuditLogger = productAuditLogger;
        this.redisTemplate = redisTemplate;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void shelf(Long productId, String idempotentKey) {
        withIdempotent(BIZ_TYPE_SHELF, idempotentKey, () -> {
            doShelf(productId, null);
            return null;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void unshelf(Long productId, String idempotentKey) {
        withIdempotent(BIZ_TYPE_UNSHELF, idempotentKey, () -> {
            doUnshelf(productId, null);
            return null;
        });
    }

    @Override
    public ShelfStatusVO status(Long productId) {
        PrdProduct product = requireProduct(productId);
        ShelfStatusVO vo = new ShelfStatusVO();
        vo.setProductId(product.getId());
        vo.setProdCode(product.getProdCode());
        vo.setProdName(product.getProdName());
        vo.setProdStatus(product.getProdStatus());
        vo.setShelfStatus(product.getShelfStatus());
        vo.setSaleStartDate(product.getSaleStartDate() == null ? null : product.getSaleStartDate().toString());
        vo.setSaleEndDate(product.getSaleEndDate() == null ? null : product.getSaleEndDate().toString());
        vo.setChannels(channels(productId));
        vo.setSaleOrgs(saleOrgs(productId));
        vo.setPendingPlans(plans(productId));
        return vo;
    }

    @Override
    public Page<ShelfRecordVO> records(ShelfRecordQueryDTO query) {
        requireProduct(query.getProductId());
        LambdaQueryWrapper<PrdProductShelfLog> wrapper = Wrappers.<PrdProductShelfLog>lambdaQuery()
                .eq(PrdProductShelfLog::getProductId, query.getProductId())
                .eq(StringUtils.hasText(query.getOperateType()), PrdProductShelfLog::getOperateType,
                        query.getOperateType())
                .orderByDesc(PrdProductShelfLog::getCreateTime)
                .orderByDesc(PrdProductShelfLog::getId);
        Page<PrdProductShelfLog> page = prdProductShelfLogMapper.selectPage(
                new Page<>(query.getPageNum(), query.getPageSize()), wrapper);
        Page<ShelfRecordVO> result = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        List<ShelfRecordVO> records = new ArrayList<>(page.getRecords().size());
        for (PrdProductShelfLog shelfLog : page.getRecords()) {
            ShelfRecordVO vo = new ShelfRecordVO();
            vo.setId(shelfLog.getId());
            vo.setProductId(shelfLog.getProductId());
            vo.setOperateType(shelfLog.getOperateType());
            vo.setBeforeStatus(shelfLog.getBeforeStatus());
            vo.setAfterStatus(shelfLog.getAfterStatus());
            vo.setChannelScope(shelfLog.getChannelScope());
            vo.setEffectiveTime(shelfLog.getEffectiveTime());
            vo.setPlanTime(shelfLog.getPlanTime());
            vo.setRemark(shelfLog.getRemark());
            vo.setOperatorId(shelfLog.getCreateBy());
            vo.setCreateTime(shelfLog.getCreateTime());
            records.add(vo);
        }
        result.setRecords(records);
        return result;
    }

    @Override
    public List<ShelfPlanVO> plans(Long productId) {
        requireProduct(productId);
        List<ShelfPlanVO> result = new ArrayList<>();
        for (PrdProductShelfPlan plan : prdProductShelfPlanMapper.selectPendingByProduct(productId)) {
            result.add(toPlanVO(plan));
        }
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long schedule(Long productId, ShelfPlanCreateDTO dto, String idempotentKey) {
        return withIdempotent(BIZ_TYPE_PLAN_CREATE, idempotentKey, () -> {
            requireProduct(productId);
            ShelfPlanAction action = ShelfPlanAction.parse(dto.getPlanAction());
            if (action == null) {
                throw new BizException(ErrorCode.PARAM_INVALID, "计划动作不合法");
            }
            if (dto.getPlanTime() == null || !dto.getPlanTime().isAfter(LocalDateTime.now())) {
                throw new BizException(ErrorCode.PARAM_INVALID, "计划执行时间须晚于当前时间");
            }
            PrdProductShelfPlan plan = new PrdProductShelfPlan();
            plan.setProductId(productId);
            plan.setPlanAction(action.name());
            plan.setPlanTime(dto.getPlanTime());
            plan.setStatus(ShelfPlanStatus.PENDING.name());
            plan.setRemark(dto.getRemark());
            prdProductShelfPlanMapper.insert(plan);
            return plan.getId();
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancelPlan(Long planId, String idempotentKey) {
        withIdempotent(BIZ_TYPE_PLAN_CANCEL, idempotentKey, () -> {
            PrdProductShelfPlan plan = planId == null ? null : prdProductShelfPlanMapper.selectById(planId);
            if (plan == null) {
                throw new BizException(ErrorCode.PRODUCT_SHELF_PLAN_NOT_FOUND);
            }
            requireProduct(plan.getProductId());
            if (prdProductShelfPlanMapper.casUpdateStatus(planId, ShelfPlanStatus.PENDING.name(),
                    ShelfPlanStatus.CANCELED.name(), LocalDateTime.now(), null, UserContextHolder.get()) == 0) {
                throw new BizException(ErrorCode.PRODUCT_SHELF_PLAN_STATUS_CONFLICT);
            }
            return null;
        });
    }

    @Override
    public int executeDuePlans() {
        List<PrdProductShelfPlan> duePlans = prdProductShelfPlanMapper.selectDue(LocalDateTime.now());
        int executed = 0;
        for (PrdProductShelfPlan plan : duePlans) {
            LocalDateTime now = LocalDateTime.now();
            try {
                if (ShelfPlanAction.SHELF == ShelfPlanAction.parse(plan.getPlanAction())) {
                    doShelf(plan.getProductId(), plan);
                } else {
                    doUnshelf(plan.getProductId(), plan);
                }
                prdProductShelfPlanMapper.casUpdateStatus(plan.getId(), ShelfPlanStatus.PENDING.name(),
                        ShelfPlanStatus.EXECUTED.name(), now, null, null);
                executed++;
            } catch (RuntimeException ex) {
                log.warn("定时上下架计划[{}]执行失败：{}", plan.getId(), ex.getMessage());
                prdProductShelfPlanMapper.casUpdateStatus(plan.getId(), ShelfPlanStatus.PENDING.name(),
                        ShelfPlanStatus.FAILED.name(), now, truncate(ex.getMessage()), null);
            }
        }
        return executed;
    }

    @Override
    public List<ProductChannelVO> channels(Long productId) {
        requireProduct(productId);
        List<ProductChannelVO> result = new ArrayList<>();
        for (PrdProductChannel channel : prdProductChannelMapper.selectByProduct(productId)) {
            result.add(toChannelVO(channel));
        }
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveChannels(Long productId, List<ChannelConfigDTO> channels, String idempotentKey) {
        withIdempotent(BIZ_TYPE_CHANNEL_SAVE, idempotentKey, () -> {
            requireProduct(productId);
            Map<String, PrdProductChannel> existing = new LinkedHashMap<>();
            for (PrdProductChannel channel : prdProductChannelMapper.selectByProduct(productId)) {
                existing.put(channel.getChannelCode(), channel);
            }
            Long operatorId = UserContextHolder.get();
            for (ChannelConfigDTO dto : channels) {
                String code = dto.getChannelCode() == null ? null : dto.getChannelCode().trim();
                if (!StringUtils.hasText(code)) {
                    throw new BizException(ErrorCode.PARAM_INVALID, "渠道编码不能为空");
                }
                PrdProductChannel channel = existing.get(code);
                if (channel == null) {
                    channel = new PrdProductChannel();
                    channel.setProductId(productId);
                    channel.setChannelCode(code);
                    channel.setChannelName(dto.getChannelName());
                    channel.setPublishStatus(PublishStatus.UNPUBLISHED.name());
                    channel.setRemark(dto.getRemark());
                    prdProductChannelMapper.insert(channel);
                    continue;
                }
                channel.setChannelName(dto.getChannelName());
                channel.setRemark(dto.getRemark());
                channel.setUpdateBy(operatorId);
                prdProductChannelMapper.updateById(channel);
            }
            return null;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void publishChannels(Long productId, ChannelPublishDTO dto, String idempotentKey) {
        withIdempotent(BIZ_TYPE_CHANNEL_PUBLISH, idempotentKey, () -> {
            PrdProduct product = requireProduct(productId);
            Set<String> configured = configuredChannelCodes(productId);
            LocalDateTime now = LocalDateTime.now();
            List<String> published = new ArrayList<>();
            for (String code : dto.getChannelCodes()) {
                if (!configured.contains(code)) {
                    throw new BizException(ErrorCode.PRODUCT_CHANNEL_NOT_FOUND);
                }
                prdProductChannelMapper.updatePublishStatus(productId, code, PublishStatus.PUBLISHED.name(), now,
                        UserContextHolder.get());
                published.add(code);
            }
            String scope = String.join(",", published);
            writeShelfLog(productId, ShelfOperateType.CHANNEL_PUBLISH, product.getShelfStatus(),
                    product.getShelfStatus(), scope, now, null, "渠道发布");
            productAuditLogger.log(ShelfOperateType.CHANNEL_PUBLISH.name(), ProductAuditLogger.TARGET_PRODUCT,
                    String.valueOf(productId), product.getProdName(), null, scope, "渠道发布");
            return null;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void offlineChannels(Long productId, ChannelPublishDTO dto, String idempotentKey) {
        withIdempotent(BIZ_TYPE_CHANNEL_OFFLINE, idempotentKey, () -> {
            PrdProduct product = requireProduct(productId);
            Set<String> configured = configuredChannelCodes(productId);
            List<String> codes = new ArrayList<>();
            for (String code : dto.getChannelCodes()) {
                if (!configured.contains(code)) {
                    throw new BizException(ErrorCode.PRODUCT_CHANNEL_NOT_FOUND);
                }
                codes.add(code);
            }
            LocalDateTime now = LocalDateTime.now();
            prdProductChannelMapper.offlineChannels(productId, codes, UserContextHolder.get());
            String scope = String.join(",", codes);
            writeShelfLog(productId, ShelfOperateType.CHANNEL_OFFLINE, product.getShelfStatus(),
                    product.getShelfStatus(), scope, now, null, "渠道下线");
            productAuditLogger.log(ShelfOperateType.CHANNEL_OFFLINE.name(), ProductAuditLogger.TARGET_PRODUCT,
                    String.valueOf(productId), product.getProdName(), scope, null, "渠道下线");
            return null;
        });
    }

    @Override
    public List<SaleOrgVO> saleOrgs(Long productId) {
        requireProduct(productId);
        List<SaleOrgVO> result = new ArrayList<>();
        for (PrdProductSaleOrg org : prdProductSaleOrgMapper.selectByProduct(productId)) {
            SaleOrgVO vo = new SaleOrgVO();
            vo.setOrgCode(org.getOrgCode());
            vo.setOrgName(org.getOrgName());
            vo.setSortNo(org.getSortNo());
            vo.setRemark(org.getRemark());
            result.add(vo);
        }
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveSaleOrgs(Long productId, List<SaleOrgSaveDTO> orgs, String idempotentKey) {
        withIdempotent(BIZ_TYPE_SALE_ORG_SAVE, idempotentKey, () -> {
            requireProduct(productId);
            Set<String> codes = new LinkedHashSet<>();
            for (SaleOrgSaveDTO dto : orgs) {
                String code = dto.getOrgCode() == null ? null : dto.getOrgCode().trim();
                if (!StringUtils.hasText(code)) {
                    throw new BizException(ErrorCode.PARAM_INVALID, "机构编码不能为空");
                }
                if (!codes.add(code)) {
                    throw new BizException(ErrorCode.PARAM_INVALID, "机构编码重复：" + code);
                }
            }
            Long operatorId = UserContextHolder.get();
            prdProductSaleOrgMapper.logicDeleteByProduct(productId, operatorId);
            int sortNo = 0;
            for (SaleOrgSaveDTO dto : orgs) {
                PrdProductSaleOrg org = new PrdProductSaleOrg();
                org.setProductId(productId);
                org.setOrgCode(dto.getOrgCode().trim());
                org.setOrgName(dto.getOrgName());
                org.setSortNo(dto.getSortNo() == null ? sortNo : dto.getSortNo());
                org.setRemark(dto.getRemark());
                prdProductSaleOrgMapper.insert(org);
                sortNo++;
            }
            return null;
        });
    }

    /**
     * 上架：R-033 门禁 → 渠道 / 机构 / 发行日期校验 → 状态条件更新 → 操作记录与审计。
     */
    private void doShelf(Long productId, PrdProductShelfPlan plan) {
        PrdProduct product = requireProduct(productId);
        ProductStatus current = ProductStatus.parse(product.getProdStatus());
        if (current == ProductStatus.ON_SHELF) {
            throw new BizException(ErrorCode.PRODUCT_STATE_CONFLICT);
        }
        if (current != ProductStatus.ISSUE_APPROVED && current != ProductStatus.OFF_SHELF) {
            // 仅发行审批通过的产品可上架（R-033）
            throw new BizException(ErrorCode.PRODUCT_SHELF_FORBIDDEN);
        }
        if (prdProductChannelMapper.countPublished(productId) == 0) {
            throw new BizException(ErrorCode.PRODUCT_SHELF_CHANNEL_MISSING);
        }
        if (prdProductSaleOrgMapper.countByProduct(productId) == 0) {
            throw new BizException(ErrorCode.PRODUCT_SHELF_ORG_MISSING);
        }
        assertWithinSalePeriod(product);
        String expectedShelf = current == ProductStatus.OFF_SHELF
                ? ShelfStatus.OFF_SHELF.name() : product.getShelfStatus();
        if (prdProductMapper.casUpdateShelf(productId, current.name(), ProductStatus.ON_SHELF.name(),
                expectedShelf, ShelfStatus.ON_SHELF.name(), UserContextHolder.get()) == 0) {
            throw new BizException(ErrorCode.PRODUCT_STATE_CONFLICT);
        }
        String scope = publishedChannelScope(productId);
        LocalDateTime now = LocalDateTime.now();
        writeShelfLog(productId, ShelfOperateType.SHELF, expectedShelf, ShelfStatus.ON_SHELF.name(), scope, now,
                plan == null ? null : plan.getPlanTime(), plan == null ? "手动上架" : "定时上架");
        productAuditLogger.log(ShelfOperateType.SHELF.name(), ProductAuditLogger.TARGET_PRODUCT,
                String.valueOf(productId), product.getProdName(), expectedShelf, ShelfStatus.ON_SHELF.name(),
                plan == null ? "产品上架" : "定时计划上架");
    }

    /**
     * 下架：仅已上架产品可下架，渠道统一下线，存量持有不受影响（R-033）。
     */
    private void doUnshelf(Long productId, PrdProductShelfPlan plan) {
        PrdProduct product = requireProduct(productId);
        if (!ProductStatus.ON_SHELF.name().equals(product.getProdStatus())) {
            throw new BizException(ErrorCode.PRODUCT_STATE_CONFLICT);
        }
        if (prdProductMapper.casUpdateShelf(productId, ProductStatus.ON_SHELF.name(),
                ProductStatus.OFF_SHELF.name(), ShelfStatus.ON_SHELF.name(), ShelfStatus.OFF_SHELF.name(),
                UserContextHolder.get()) == 0) {
            throw new BizException(ErrorCode.PRODUCT_STATE_CONFLICT);
        }
        String scope = publishedChannelScope(productId);
        prdProductChannelMapper.offlinePublished(productId, UserContextHolder.get());
        LocalDateTime now = LocalDateTime.now();
        writeShelfLog(productId, ShelfOperateType.UNSHELF, ShelfStatus.ON_SHELF.name(),
                ShelfStatus.OFF_SHELF.name(), scope, now, plan == null ? null : plan.getPlanTime(),
                plan == null ? "手动下架" : "定时下架");
        productAuditLogger.log(ShelfOperateType.UNSHELF.name(), ProductAuditLogger.TARGET_PRODUCT,
                String.valueOf(productId), product.getProdName(), ProductStatus.ON_SHELF.name(),
                ProductStatus.OFF_SHELF.name(), plan == null ? "产品下架" : "定时计划下架");
    }

    /**
     * 发行日期校验：上架当日须落在发行起止日期范围内。
     */
    private void assertWithinSalePeriod(PrdProduct product) {
        LocalDate today = LocalDate.now();
        if (product.getSaleStartDate() == null || product.getSaleEndDate() == null
                || today.isBefore(product.getSaleStartDate()) || today.isAfter(product.getSaleEndDate())) {
            throw new BizException(ErrorCode.PRODUCT_SHELF_DATE_INVALID);
        }
    }

    private void writeShelfLog(Long productId, ShelfOperateType operateType, String beforeStatus,
                               String afterStatus, String channelScope, LocalDateTime effectiveTime,
                               LocalDateTime planTime, String remark) {
        PrdProductShelfLog shelfLog = new PrdProductShelfLog();
        shelfLog.setProductId(productId);
        shelfLog.setOperateType(operateType.name());
        shelfLog.setBeforeStatus(beforeStatus);
        shelfLog.setAfterStatus(afterStatus);
        shelfLog.setChannelScope(channelScope);
        shelfLog.setEffectiveTime(effectiveTime);
        shelfLog.setPlanTime(planTime);
        shelfLog.setRemark(remark);
        prdProductShelfLogMapper.insert(shelfLog);
    }

    private Set<String> configuredChannelCodes(Long productId) {
        Set<String> codes = new LinkedHashSet<>();
        for (PrdProductChannel channel : prdProductChannelMapper.selectByProduct(productId)) {
            codes.add(channel.getChannelCode());
        }
        return codes;
    }

    private String publishedChannelScope(Long productId) {
        return prdProductChannelMapper.selectByProduct(productId).stream()
                .filter(channel -> PublishStatus.PUBLISHED.name().equals(channel.getPublishStatus()))
                .map(PrdProductChannel::getChannelCode)
                .collect(Collectors.joining(","));
    }

    private ShelfPlanVO toPlanVO(PrdProductShelfPlan plan) {
        ShelfPlanVO vo = new ShelfPlanVO();
        vo.setId(plan.getId());
        vo.setProductId(plan.getProductId());
        vo.setPlanAction(plan.getPlanAction());
        vo.setPlanTime(plan.getPlanTime());
        vo.setStatus(plan.getStatus());
        vo.setExecutedTime(plan.getExecutedTime());
        vo.setFailReason(plan.getFailReason());
        vo.setRemark(plan.getRemark());
        return vo;
    }

    private ProductChannelVO toChannelVO(PrdProductChannel channel) {
        ProductChannelVO vo = new ProductChannelVO();
        vo.setChannelCode(channel.getChannelCode());
        vo.setChannelName(channel.getChannelName());
        vo.setPublishStatus(channel.getPublishStatus());
        vo.setPublishTime(channel.getPublishTime());
        return vo;
    }

    /**
     * 产品读取与数据范围校验：非超级管理员仅可操作本人产品，否则按不存在处理（R-037、R-038）。
     */
    private PrdProduct requireProduct(Long productId) {
        PrdProduct product = productId == null ? null : prdProductMapper.selectById(productId);
        if (product == null) {
            throw new BizException(ErrorCode.PRODUCT_NOT_FOUND);
        }
        if (!UserContextHolder.isSuperAdmin() && !Objects.equals(product.getOwnerUserId(), UserContextHolder.get())) {
            throw new BizException(ErrorCode.PRODUCT_NOT_FOUND);
        }
        return product;
    }

    private static String truncate(String message) {
        if (message == null) {
            return null;
        }
        return message.length() <= MAX_FAIL_REASON ? message : message.substring(0, MAX_FAIL_REASON);
    }

    /**
     * 幂等执行：先抢占幂等键，业务失败则释放键位以便重试（R-035）。
     */
    private <T> T withIdempotent(String bizType, String idempotentKey, Supplier<T> action) {
        IdempotentUtil.check(redisTemplate, bizType, idempotentKey);
        try {
            return action.get();
        } catch (RuntimeException ex) {
            IdempotentUtil.release(redisTemplate, bizType, idempotentKey);
            throw ex;
        }
    }
}
