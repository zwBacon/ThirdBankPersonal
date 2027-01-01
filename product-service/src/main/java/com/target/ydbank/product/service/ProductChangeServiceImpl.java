package com.target.ydbank.product.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import com.target.ydbank.iam.core.IdempotentUtil;
import com.target.ydbank.iam.core.contract.dto.ApprovalInstanceDTO;
import com.target.ydbank.iam.core.contract.dto.ApprovalSubmitCommand;
import com.target.ydbank.product.dto.ChangeCompareItemVO;
import com.target.ydbank.product.dto.ChangeCompareVO;
import com.target.ydbank.product.dto.ChangeImpactVO;
import com.target.ydbank.product.dto.ChangeInitiateDTO;
import com.target.ydbank.product.dto.ChangeItemDTO;
import com.target.ydbank.product.dto.ChangeSubmitDTO;
import com.target.ydbank.product.dto.ChangeVersionDetailVO;
import com.target.ydbank.product.dto.ChangeVersionQueryDTO;
import com.target.ydbank.product.dto.ChangeVersionVO;
import com.target.ydbank.product.entity.PrdFieldDef;
import com.target.ydbank.product.entity.PrdProduct;
import com.target.ydbank.product.entity.PrdProductExt;
import com.target.ydbank.product.entity.PrdProductVersion;
import com.target.ydbank.product.enums.ChangeStatus;
import com.target.ydbank.product.enums.ChangeType;
import com.target.ydbank.product.enums.ProductStatus;
import com.target.ydbank.product.mapper.PrdFieldDefMapper;
import com.target.ydbank.product.mapper.PrdProductExtMapper;
import com.target.ydbank.product.mapper.PrdProductMapper;
import com.target.ydbank.product.mapper.PrdProductVersionMapper;
import com.target.ydbank.product.support.ProductApprovalGateway;
import com.target.ydbank.product.support.ProductApprovalSynchronizer;
import com.target.ydbank.product.support.ProductAuditLogger;
import com.target.ydbank.product.support.ProductConstants;
import com.target.ydbank.product.support.ProductFieldSupport;
import com.target.ydbank.product.support.ProductJsonSupport;
import com.target.ydbank.product.support.UserContextHolder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;

/**
 * 产品变更实现。
 * <p>
 * 依据《产品中心》11.10 与《附录 C》R-034、R-035：变更版本号递增生成，变更前后值 JSON 快照留存；
 * 提交须存在启用审批模板，已上架产品流转为变更审批中（条件更新）；审批通过后应用新值并生效；
 * 已生效版本不可覆盖；关键要素变更须确认存量影响；强制变更仅超级管理员可用且全程审计告警。
 */
@Service
public class ProductChangeServiceImpl implements ProductChangeService {

    /** 发起变更幂等业务类型 */
    private static final String BIZ_TYPE_INITIATE = "PRODUCT_CHANGE_INITIATE";

    /** 保存变更项幂等业务类型 */
    private static final String BIZ_TYPE_SAVE_ITEMS = "PRODUCT_CHANGE_SAVE_ITEMS";

    /** 提交变更审批幂等业务类型 */
    private static final String BIZ_TYPE_SUBMIT = "PRODUCT_CHANGE_SUBMIT";

    /** 默认紧急程度 */
    private static final String DEFAULT_URGENCY = "NORMAL";

    /** 关键要素：利率、期限与起存金额，变更须确认存量业务影响 */
    private static final Set<String> CRITICAL_FIELDS = Set.of(
            ProductFieldSupport.FIELD_EXEC_RATE,
            ProductFieldSupport.FIELD_TERM_VALUE,
            ProductFieldSupport.FIELD_TERM_UNIT,
            ProductFieldSupport.FIELD_MIN_AMOUNT);

    /** 不可变更的标识类要素 */
    private static final Set<String> IMMUTABLE_FIELDS = Set.of(
            ProductFieldSupport.FIELD_PROD_CODE,
            ProductFieldSupport.FIELD_PROD_TYPE_CODE);

    private static final Logger log = LoggerFactory.getLogger(ProductChangeServiceImpl.class);

    private final PrdProductMapper prdProductMapper;

    private final PrdProductExtMapper prdProductExtMapper;

    private final PrdProductVersionMapper prdProductVersionMapper;

    private final PrdFieldDefMapper prdFieldDefMapper;

    private final ProductApprovalGateway productApprovalGateway;

    private final ProductAuditLogger productAuditLogger;

    private final StringRedisTemplate redisTemplate;

    public ProductChangeServiceImpl(PrdProductMapper prdProductMapper, PrdProductExtMapper prdProductExtMapper,
                                    PrdProductVersionMapper prdProductVersionMapper,
                                    PrdFieldDefMapper prdFieldDefMapper,
                                    ProductApprovalGateway productApprovalGateway,
                                    ProductAuditLogger productAuditLogger, StringRedisTemplate redisTemplate) {
        this.prdProductMapper = prdProductMapper;
        this.prdProductExtMapper = prdProductExtMapper;
        this.prdProductVersionMapper = prdProductVersionMapper;
        this.prdFieldDefMapper = prdFieldDefMapper;
        this.productApprovalGateway = productApprovalGateway;
        this.productAuditLogger = productAuditLogger;
        this.redisTemplate = redisTemplate;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long initiate(Long productId, ChangeInitiateDTO dto, String idempotentKey) {
        return withIdempotent(BIZ_TYPE_INITIATE, idempotentKey, () -> doInitiate(productId, dto));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveItems(Long versionId, List<ChangeItemDTO> items, String idempotentKey) {
        withIdempotent(BIZ_TYPE_SAVE_ITEMS, idempotentKey, () -> {
            doSaveItems(versionId, items);
            return null;
        });
    }

    @Override
    public ChangeCompareVO compare(Long versionId) {
        PrdProductVersion version = requireVersion(versionId);
        PrdProduct product = requireProduct(version.getProductId());
        return buildCompare(version, product);
    }

    @Override
    public ChangeImpactVO impact(Long versionId) {
        PrdProductVersion version = requireVersion(versionId);
        PrdProduct product = requireProduct(version.getProductId());
        ChangeCompareVO compare = buildCompare(version, product);
        return buildImpact(version, compare);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submit(Long versionId, ChangeSubmitDTO dto, String idempotentKey) {
        withIdempotent(BIZ_TYPE_SUBMIT, idempotentKey, () -> {
            doSubmit(versionId, dto, idempotentKey);
            return null;
        });
    }

    @Override
    public Page<ChangeVersionVO> page(ChangeVersionQueryDTO query) {
        PrdProduct product = requireProduct(query.getProductId());
        LambdaQueryWrapper<PrdProductVersion> wrapper = Wrappers.<PrdProductVersion>lambdaQuery()
                .eq(PrdProductVersion::getProductId, query.getProductId())
                .eq(StringUtils.hasText(query.getChangeStatus()), PrdProductVersion::getChangeStatus,
                        query.getChangeStatus())
                .orderByDesc(PrdProductVersion::getVersionNo);
        Page<PrdProductVersion> page = prdProductVersionMapper.selectPage(
                new Page<>(query.getPageNum(), query.getPageSize()), wrapper);
        Page<ChangeVersionVO> result = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        List<ChangeVersionVO> records = new ArrayList<>(page.getRecords().size());
        for (PrdProductVersion version : page.getRecords()) {
            records.add(buildVersionVO(version, product));
        }
        result.setRecords(records);
        return result;
    }

    @Override
    public ChangeVersionDetailVO detail(Long versionId) {
        PrdProductVersion version = requireVersion(versionId);
        PrdProduct product = requireProduct(version.getProductId());
        if (ChangeStatus.APPROVING.name().equals(version.getChangeStatus())) {
            syncApproval(product);
            PrdProductVersion refreshed = prdProductVersionMapper.selectById(versionId);
            if (refreshed != null) {
                version = refreshed;
            }
        }
        ChangeCompareVO compare = buildCompare(version, product);
        ChangeVersionDetailVO detail = new ChangeVersionDetailVO();
        fillVersionVO(detail, version, product);
        detail.setItems(compare.getItems());
        detail.setCriticalFields(changedCriticalFields(compare));
        return detail;
    }

    @Override
    public ApprovalInstanceDTO syncApproval(PrdProduct product) {
        try {
            PrdProductVersion version = prdProductVersionMapper.selectApproving(product.getId());
            if (version == null) {
                return null;
            }
            ApprovalInstanceDTO instance = productApprovalGateway.getInstance(version.getId(),
                    ProductConstants.BIZ_TYPE_CHANGE);
            if (instance == null) {
                return null;
            }
            switch (instance.getStatus() == null ? "" : instance.getStatus()) {
                case ProductApprovalSynchronizer.APPROVAL_APPROVED ->
                        applyApproved(version, product, ChangeStatus.APPROVING, ChangeStatus.EFFECTIVE);
                case ProductApprovalSynchronizer.APPROVAL_REJECTED ->
                        applyApproved(version, product, ChangeStatus.APPROVING, ChangeStatus.REJECTED);
                default -> {
                    // 审批中或待提交由台账手动提交处理，此处不做状态推进
                }
            }
            return instance;
        } catch (RuntimeException ex) {
            log.warn("产品[{}]变更审批状态同步失败：{}", product.getId(), ex.getMessage());
            return null;
        }
    }

    /**
     * 发起变更：产品须已发行（已上架或已下架），版本号取最大值加一，快照变更前要素。
     */
    private Long doInitiate(Long productId, ChangeInitiateDTO dto) {
        Long userId = requireUser();
        PrdProduct product = requireProduct(productId);
        if (!ProductStatus.ON_SHELF.name().equals(product.getProdStatus())
                && !ProductStatus.OFF_SHELF.name().equals(product.getProdStatus())) {
            throw new BizException(ErrorCode.PRODUCT_CHANGE_FORBIDDEN);
        }
        boolean force = Boolean.TRUE.equals(dto.getForce());
        if (force && !UserContextHolder.isSuperAdmin()) {
            throw new BizException(ErrorCode.PRODUCT_CHANGE_FORCE_FORBIDDEN);
        }
        if (dto.getEffectiveDate() != null && dto.getEffectiveDate().isBefore(LocalDate.now())) {
            throw new BizException(ErrorCode.PARAM_INVALID, "变更生效日期不得早于当前日期");
        }
        Integer maxVersion = prdProductVersionMapper.selectMaxVersionNo(productId);
        PrdProductVersion version = new PrdProductVersion();
        version.setProductId(productId);
        version.setVersionNo((maxVersion == null ? 0 : maxVersion) + 1);
        version.setChangeType(force ? ChangeType.FORCE.name() : ChangeType.CHANGE.name());
        version.setChangeReason(dto.getChangeReason());
        version.setEffectiveDate(dto.getEffectiveDate());
        version.setChangeStatus(ChangeStatus.DRAFT.name());
        version.setBeforeValue(ProductJsonSupport.write(currentValues(product)));
        version.setRemark(dto.getRemark());
        try {
            prdProductVersionMapper.insert(version);
        } catch (DuplicateKeyException ex) {
            // 唯一索引兜底并发发起，返回状态冲突
            throw new BizException(ErrorCode.PRODUCT_STATE_CONFLICT);
        }
        productAuditLogger.log("CHANGE_INITIATE", ProductAuditLogger.TARGET_VERSION,
                String.valueOf(version.getId()), product.getProdName(), version.getBeforeValue(), null,
                force ? "发起强制变更" : "发起产品变更");
        return version.getId();
    }

    /**
     * 保存变更项：仅草稿版本可改，字段须在产品快照范围内且值合法。
     */
    private void doSaveItems(Long versionId, List<ChangeItemDTO> items) {
        PrdProductVersion version = requireVersion(versionId);
        PrdProduct product = requireProduct(version.getProductId());
        if (!ChangeStatus.DRAFT.name().equals(version.getChangeStatus())) {
            throw new BizException(ErrorCode.PRODUCT_CHANGE_STATUS_CONFLICT);
        }
        List<ChangeItemDTO> itemList = items == null ? List.of() : items;
        Map<String, String> values = new LinkedHashMap<>();
        for (ChangeItemDTO item : itemList) {
            if (item == null || !StringUtils.hasText(item.getFieldCode())) {
                throw new BizException(ErrorCode.PARAM_INVALID, "字段编码不能为空");
            }
            values.put(item.getFieldCode().trim(), ProductFieldSupport.normalize(item.getFieldValue()));
        }
        Map<String, PrdFieldDef> defs = fieldDefs(product);
        ProductFieldSupport.assertInSnapshot(defs, values);
        assertNotChangingImmutable(version, values);
        ProductFieldSupport.validateValues(defs, values);
        Map<String, String> after = ProductJsonSupport.read(version.getAfterValue());
        if (after.isEmpty()) {
            after = ProductJsonSupport.read(version.getBeforeValue());
        }
        after.putAll(values);
        version.setAfterValue(ProductJsonSupport.write(after));
        version.setUpdateBy(UserContextHolder.get());
        if (prdProductVersionMapper.updateById(version) == 0) {
            throw new BizException(ErrorCode.OPTIMISTIC_LOCK_CONFLICT);
        }
    }

    /**
     * 提交变更：草稿且存在变更项；关键要素须确认存量影响；走审批或强制通道。
     * <p>
     * 审批提交沿用本次提交的幂等键透传（R-035），防止跨服务重复创建审批实例。
     */
    private void doSubmit(Long versionId, ChangeSubmitDTO dto, String idempotentKey) {
        Long userId = requireUser();
        PrdProductVersion version = requireVersion(versionId);
        PrdProduct product = requireProduct(version.getProductId());
        if (!ChangeStatus.DRAFT.name().equals(version.getChangeStatus())) {
            throw new BizException(ErrorCode.PRODUCT_CHANGE_STATUS_CONFLICT);
        }
        Map<String, String> before = ProductJsonSupport.read(version.getBeforeValue());
        Map<String, String> after = ProductJsonSupport.read(version.getAfterValue());
        Map<String, String> changed = diff(before, after);
        if (changed.isEmpty()) {
            throw new BizException(ErrorCode.PRODUCT_CHANGE_ITEMS_EMPTY);
        }
        List<String> criticalFields = changed.keySet().stream().filter(CRITICAL_FIELDS::contains).toList();
        if (ChangeType.FORCE.name().equals(version.getChangeType())) {
            if (!UserContextHolder.isSuperAdmin()) {
                throw new BizException(ErrorCode.PRODUCT_CHANGE_FORCE_FORBIDDEN);
            }
            forceApply(version, product, changed);
            return;
        }
        if (!criticalFields.isEmpty() && !Boolean.TRUE.equals(dto == null ? null : dto.getConfirmStockImpact())) {
            throw new BizException(ErrorCode.PRODUCT_CHANGE_STOCK_IMPACT_UNCONFIRMED);
        }
        if (!productApprovalGateway.hasEnabledFlow(ProductConstants.BIZ_TYPE_CHANGE)) {
            throw new BizException(ErrorCode.PRODUCT_APPROVAL_TEMPLATE_UNAVAILABLE);
        }
        if (ProductStatus.ON_SHELF.name().equals(product.getProdStatus())
                && prdProductMapper.casUpdateStatus(product.getId(), ProductStatus.ON_SHELF.name(),
                ProductStatus.CHANGING.name(), null, userId) == 0) {
            throw new BizException(ErrorCode.PRODUCT_STATE_CONFLICT);
        }
        if (prdProductVersionMapper.casUpdateStatus(versionId, ChangeStatus.DRAFT.name(),
                ChangeStatus.APPROVING.name(), null, null, userId) == 0) {
            throw new BizException(ErrorCode.PRODUCT_CHANGE_STATUS_CONFLICT);
        }
        ApprovalInstanceDTO instance = productApprovalGateway.submit(buildSubmitCommand(version, product, userId),
                idempotentKey);
        if (instance == null || instance.getId() == null) {
            throw new BizException(ErrorCode.SYSTEM_ERROR, "审批实例创建失败");
        }
        if (ProductApprovalSynchronizer.APPROVAL_PENDING_SUBMIT.equals(instance.getStatus())) {
            // 模板在提交瞬间失效：回退版本与产品状态，允许重试
            prdProductVersionMapper.casUpdateStatus(versionId, ChangeStatus.APPROVING.name(),
                    ChangeStatus.DRAFT.name(), null, null, userId);
            if (ProductStatus.CHANGING.name().equals(product.getProdStatus())) {
                prdProductMapper.casUpdateStatus(product.getId(), ProductStatus.CHANGING.name(),
                        ProductStatus.ON_SHELF.name(), null, userId);
            }
            throw new BizException(ErrorCode.PRODUCT_APPROVAL_TEMPLATE_UNAVAILABLE);
        }
        prdProductVersionMapper.casUpdateStatus(versionId, ChangeStatus.APPROVING.name(),
                ChangeStatus.APPROVING.name(), instance.getId(), null, userId);
        productAuditLogger.log("CHANGE_SUBMIT", ProductAuditLogger.TARGET_VERSION, String.valueOf(versionId),
                product.getProdName(), version.getBeforeValue(), version.getAfterValue(), "提交产品变更审批");
    }

    /**
     * 强制变更：超级管理员通道，跳过审批立即生效，记录错误级告警与审计。
     */
    private void forceApply(PrdProductVersion version, PrdProduct product, Map<String, String> changed) {
        Map<String, String> before = collectBefore(product, changed);
        applyValues(product, changed);
        if (prdProductVersionMapper.casUpdateStatus(version.getId(), ChangeStatus.DRAFT.name(),
                ChangeStatus.EFFECTIVE.name(), null, effectiveDate(version), UserContextHolder.get()) == 0) {
            throw new BizException(ErrorCode.PRODUCT_CHANGE_STATUS_CONFLICT);
        }
        productAuditLogger.log("CHANGE_FORCE", ProductAuditLogger.TARGET_VERSION, String.valueOf(version.getId()),
                product.getProdName(), ProductJsonSupport.write(before), version.getAfterValue(),
                "强制变更立即生效");
        log.error("[产品变更告警] 强制变更已生效，productId={}，versionNo={}，operatorId={}",
                product.getId(), version.getVersionNo(), UserContextHolder.get());
    }

    /**
     * 审批结果应用：通过则写入新值并置版本生效、产品回到已上架；拒绝则版本拒绝并回退状态。
     */
    private void applyApproved(PrdProductVersion version, PrdProduct product, ChangeStatus expected,
                               ChangeStatus target) {
        if (target == ChangeStatus.EFFECTIVE) {
            Map<String, String> after = ProductJsonSupport.read(version.getAfterValue());
            Map<String, String> before = ProductJsonSupport.read(version.getBeforeValue());
            Map<String, String> changed = diff(before, after);
            if (!changed.isEmpty()) {
                applyValues(product, changed);
            }
        }
        if (prdProductVersionMapper.casUpdateStatus(version.getId(), expected.name(), target.name(), null,
                target == ChangeStatus.EFFECTIVE ? effectiveDate(version) : null,
                UserContextHolder.get()) == 0) {
            return;
        }
        if (ProductStatus.CHANGING.name().equals(product.getProdStatus())
                && prdProductMapper.casUpdateStatus(product.getId(), ProductStatus.CHANGING.name(),
                ProductStatus.ON_SHELF.name(), null, UserContextHolder.get()) > 0) {
            product.setProdStatus(ProductStatus.ON_SHELF.name());
        }
        productAuditLogger.log(target == ChangeStatus.EFFECTIVE ? "CHANGE_APPROVE" : "CHANGE_REJECT",
                ProductAuditLogger.TARGET_VERSION, String.valueOf(version.getId()), product.getProdName(),
                version.getBeforeValue(), target == ChangeStatus.EFFECTIVE ? version.getAfterValue() : null,
                target == ChangeStatus.EFFECTIVE ? "变更审批通过并生效" : "变更审批拒绝");
    }

    /**
     * 变更值写入产品主表冗余列与扩展要素表。
     */
    private void applyValues(PrdProduct product, Map<String, String> values) {
        ProductFieldSupport.applyBaseValues(product, values);
        product.setUpdateBy(UserContextHolder.get());
        if (prdProductMapper.updateById(product) == 0) {
            throw new BizException(ErrorCode.OPTIMISTIC_LOCK_CONFLICT);
        }
        Map<String, PrdFieldDef> defs = fieldDefs(product);
        Long operatorId = UserContextHolder.get();
        for (Map.Entry<String, String> entry : values.entrySet()) {
            if (prdProductExtMapper.updateValue(product.getId(), entry.getKey(), entry.getValue(), operatorId) > 0) {
                continue;
            }
            PrdFieldDef def = defs.get(entry.getKey());
            if (def == null) {
                continue;
            }
            PrdProductExt ext = new PrdProductExt();
            ext.setProductId(product.getId());
            ext.setFieldCode(entry.getKey());
            ext.setFieldValue(entry.getValue());
            ext.setStage(def.getStage());
            ext.setFieldVersion(def.getDefVersion());
            ext.setGroupName(def.getGroupName());
            ext.setSortNo(def.getSortNo() == null ? 0 : def.getSortNo());
            try {
                prdProductExtMapper.insert(ext);
            } catch (DuplicateKeyException ex) {
                prdProductExtMapper.updateValue(product.getId(), entry.getKey(), entry.getValue(), operatorId);
            }
        }
    }

    private ChangeCompareVO buildCompare(PrdProductVersion version, PrdProduct product) {
        Map<String, String> before = ProductJsonSupport.read(version.getBeforeValue());
        Map<String, String> after = ProductJsonSupport.read(version.getAfterValue());
        Map<String, PrdFieldDef> defs = fieldDefs(product);
        Set<String> codes = new LinkedHashSet<>();
        codes.addAll(before.keySet());
        codes.addAll(after.keySet());
        List<ChangeCompareItemVO> items = new ArrayList<>();
        int changedCount = 0;
        for (String code : codes) {
            String beforeValue = before.get(code);
            String afterValue = after.isEmpty() ? beforeValue : after.get(code);
            boolean changed = !Objects.equals(beforeValue, afterValue);
            ChangeCompareItemVO item = new ChangeCompareItemVO();
            item.setFieldCode(code);
            PrdFieldDef def = defs.get(code);
            item.setFieldName(def == null ? code : def.getFieldName());
            item.setBeforeValue(beforeValue);
            item.setAfterValue(afterValue);
            item.setChanged(changed);
            item.setCritical(CRITICAL_FIELDS.contains(code));
            if (changed) {
                changedCount++;
            }
            items.add(item);
        }
        ChangeCompareVO compare = new ChangeCompareVO();
        compare.setVersionId(version.getId());
        compare.setVersionNo(version.getVersionNo());
        compare.setChangeStatus(version.getChangeStatus());
        compare.setItems(items);
        compare.setChangedCount(changedCount);
        return compare;
    }

    private ChangeImpactVO buildImpact(PrdProductVersion version, ChangeCompareVO compare) {
        List<String> criticalCodes = changedCriticalFields(compare);
        List<String> criticalNames = new ArrayList<>();
        for (ChangeCompareItemVO item : compare.getItems()) {
            if (item.isCritical() && item.isChanged()) {
                criticalNames.add(item.getFieldName());
            }
        }
        ChangeImpactVO impact = new ChangeImpactVO();
        impact.setVersionId(version.getId());
        impact.setCriticalFields(criticalCodes);
        impact.setCriticalFieldNames(criticalNames);
        impact.setConfirmRequired(!criticalCodes.isEmpty());
        impact.setTip(criticalCodes.isEmpty()
                ? "本次变更不涉及利率、期限等关键要素，无需确认存量业务影响"
                : "本次变更涉及利率、期限等关键要素，须确认对存量业务的影响后再提交审批");
        return impact;
    }

    private List<String> changedCriticalFields(ChangeCompareVO compare) {
        List<String> codes = new ArrayList<>();
        for (ChangeCompareItemVO item : compare.getItems()) {
            if (item.isCritical() && item.isChanged()) {
                codes.add(item.getFieldCode());
            }
        }
        return codes;
    }

    /**
     * 不可变更要素校验：产品代码与类型编码为标识类字段，任何变更通道均禁止修改。
     */
    private void assertNotChangingImmutable(PrdProductVersion version, Map<String, String> values) {
        Map<String, String> before = ProductJsonSupport.read(version.getBeforeValue());
        for (Map.Entry<String, String> entry : values.entrySet()) {
            if (!IMMUTABLE_FIELDS.contains(entry.getKey())) {
                continue;
            }
            if (!Objects.equals(before.get(entry.getKey()), entry.getValue())) {
                throw new BizException(ErrorCode.PARAM_INVALID, "产品代码与类型编码不可变更");
            }
        }
    }

    private Map<String, String> diff(Map<String, String> before, Map<String, String> after) {
        Map<String, String> changed = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : after.entrySet()) {
            if (!Objects.equals(before.get(entry.getKey()), entry.getValue())) {
                changed.put(entry.getKey(), entry.getValue());
            }
        }
        return changed;
    }

    private Map<String, String> collectBefore(PrdProduct product, Map<String, String> changed) {
        Map<String, String> current = currentValues(product);
        Map<String, String> before = new LinkedHashMap<>();
        for (String code : changed.keySet()) {
            before.put(code, current.get(code));
        }
        return before;
    }

    /**
     * 产品当前全部要素值：扩展要素为准，基础信息以主表冗余列为准。
     */
    private Map<String, String> currentValues(PrdProduct product) {
        Map<String, String> values = new LinkedHashMap<>();
        for (PrdProductExt ext : prdProductExtMapper.selectByProduct(product.getId())) {
            if (ext.getFieldValue() != null) {
                values.put(ext.getFieldCode(), ext.getFieldValue());
            }
        }
        values.putAll(ProductFieldSupport.collectBaseValues(product));
        return values;
    }

    private Map<String, PrdFieldDef> fieldDefs(PrdProduct product) {
        return ProductFieldSupport.indexByCode(prdFieldDefMapper.selectByTypeAndVersion(product.getProdTypeId(),
                product.getFieldVersion()));
    }

    private LocalDate effectiveDate(PrdProductVersion version) {
        return version.getEffectiveDate() == null ? LocalDate.now() : version.getEffectiveDate();
    }

    private ApprovalSubmitCommand buildSubmitCommand(PrdProductVersion version, PrdProduct product, Long userId) {
        ApprovalSubmitCommand command = new ApprovalSubmitCommand();
        command.setModuleCode(ProductConstants.MODULE_CODE);
        command.setBizType(ProductConstants.BIZ_TYPE_CHANGE);
        command.setBizId(String.valueOf(version.getId()));
        command.setBizNo(product.getProdCode() + "-V" + version.getVersionNo());
        command.setBizTitle(product.getProdName() + " 产品变更");
        command.setUrgency(DEFAULT_URGENCY);
        command.setSubmitUserId(userId);
        return command;
    }

    private ChangeVersionVO buildVersionVO(PrdProductVersion version, PrdProduct product) {
        ChangeVersionVO vo = new ChangeVersionVO();
        fillVersionVO(vo, version, product);
        return vo;
    }

    private void fillVersionVO(ChangeVersionVO vo, PrdProductVersion version, PrdProduct product) {
        vo.setId(version.getId());
        vo.setProductId(version.getProductId());
        vo.setProdCode(product.getProdCode());
        vo.setProdName(product.getProdName());
        vo.setVersionNo(version.getVersionNo());
        vo.setChangeType(version.getChangeType());
        vo.setChangeReason(version.getChangeReason());
        vo.setChangeStatus(version.getChangeStatus());
        vo.setEffectiveDate(version.getEffectiveDate());
        vo.setInstanceId(version.getInstanceId());
        vo.setCreateBy(version.getCreateBy());
        vo.setCreateTime(version.getCreateTime());
    }

    private PrdProductVersion requireVersion(Long versionId) {
        PrdProductVersion version = versionId == null ? null : prdProductVersionMapper.selectById(versionId);
        if (version == null) {
            throw new BizException(ErrorCode.PRODUCT_CHANGE_VERSION_NOT_FOUND);
        }
        return version;
    }

    /**
     * 产品读取与数据范围校验：非超级管理员仅可操作本人产品（R-037、R-038）。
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

    private Long requireUser() {
        Long userId = UserContextHolder.get();
        if (userId == null) {
            throw new BizException(ErrorCode.UNAUTHENTICATED);
        }
        return userId;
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
