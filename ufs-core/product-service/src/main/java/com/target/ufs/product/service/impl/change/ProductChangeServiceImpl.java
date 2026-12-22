package com.target.ufs.product.service.impl.change;

import com.target.ufs.common.core.exception.BizException;
import com.target.ufs.product.common.enums.ApprovalStatusEnum;
import com.target.ufs.product.common.enums.BizTypeEnum;
import com.target.ufs.product.common.enums.ChangeApplyStatusEnum;
import com.target.ufs.product.common.enums.ChangeLevelEnum;
import com.target.ufs.product.common.enums.ChangeStatusEnum;
import com.target.ufs.product.common.enums.ChangeTypeEnum;
import com.target.ufs.product.common.enums.ErrorCodeEnum;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.product.common.ProductConstants;
import com.target.ufs.product.common.statemachine.ProductStatusMachine;
import com.target.ufs.product.common.util.ProductDateRangeUtils;
import com.target.ufs.product.dto.request.change.ChangeSaveRequest;
import com.target.ufs.product.dto.response.change.ChangeDetailVO;
import com.target.ufs.product.dto.response.change.SubmitResultVO;
import com.target.ufs.product.entity.approval.AurumApprovalInstance;
import com.target.ufs.product.entity.change.AurumProductChange;
import com.target.ufs.product.entity.change.AurumProductChangeImpact;
import com.target.ufs.product.entity.change.AurumProductChangeItem;
import com.target.ufs.product.entity.product.AurumProduct;
import com.target.ufs.product.mapper.approval.AurumApprovalInstanceMapper;
import com.target.ufs.product.mapper.change.AurumProductChangeImpactMapper;
import com.target.ufs.product.mapper.change.AurumProductChangeItemMapper;
import com.target.ufs.product.mapper.change.AurumProductChangeMapper;
import com.target.ufs.product.mapper.product.AurumProductMapper;
import com.target.ufs.product.service.approval.ApprovalService;
import com.target.ufs.product.service.change.ProductChangeService;
import com.target.ufs.product.service.version.ProductVersionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ProductChangeServiceImpl implements ProductChangeService {

    private final AurumProductChangeMapper changeMapper;
    private final AurumProductChangeItemMapper changeItemMapper;
    private final AurumProductChangeImpactMapper changeImpactMapper;
    private final AurumProductMapper productMapper;
    private final AurumApprovalInstanceMapper approvalInstanceMapper;
    private final ApprovalService approvalService;
    private final com.target.ufs.product.service.product.ProductStateService productStateService;
    private final ProductVersionService productVersionService;

    @Override
    public Page<AurumProductChange> page(Integer pageNum, Integer pageSize,
                                         Long productId, String status, String applyStatus, String keyword) {
        Page<AurumProductChange> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<AurumProductChange> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(productId != null, AurumProductChange::getProductId,
                        productId == null ? null : String.valueOf(productId))
                .eq(StringUtils.hasText(status), AurumProductChange::getStatus, status)
                .eq(StringUtils.hasText(applyStatus), AurumProductChange::getApplyStatus, applyStatus)
                .and(StringUtils.hasText(keyword), w -> w
                        .like(AurumProductChange::getChangeCode, keyword)
                        .or()
                        .like(AurumProductChange::getProductName, keyword)
                        .or()
                        .like(AurumProductChange::getProductCode, keyword))
                .orderByDesc(AurumProductChange::getCreatedAt);
        return changeMapper.selectPage(page, wrapper);
    }

    /** 3.23.8 状态计数（M23：SQL 聚合） */
    @Override
    public Map<String, Long> statusCount(Long productId, String keyword) {
        QueryWrapper<AurumProductChange> qw = new QueryWrapper<>();
        qw.select("status", "COUNT(*) AS cnt")
                .eq("deleted_flag", ProductConstants.LOGIC_NOT_DELETED_STR);
        if (productId != null) {
            qw.eq("product_id", String.valueOf(productId));
        }
        if (StringUtils.hasText(keyword)) {
            qw.and(w -> w.like("change_code", keyword)
                    .or().like("product_name", keyword)
                    .or().like("product_code", keyword));
        }
        qw.groupBy("status");

        List<Map<String, Object>> rows = changeMapper.selectMaps(qw);

        Map<String, Long> byStatus = new LinkedHashMap<>();
        long all = 0L;
        for (Map<String, Object> row : rows) {
            Object statusVal = row.get("status");
            Object cntVal = row.get("cnt");
            long cnt = (cntVal instanceof Number) ? ((Number) cntVal).longValue() : 0L;
            byStatus.merge(statusVal == null ? "" : String.valueOf(statusVal), cnt, Long::sum);
            all += cnt;
        }

        Map<String, Long> counts = new LinkedHashMap<>();
        counts.put("ALL", all);
        for (ChangeStatusEnum e : ChangeStatusEnum.values()) {
            counts.put(e.getCode(), byStatus.getOrDefault(e.getCode(), 0L));
        }
        return counts;
    }

    @Override
    public ChangeDetailVO detail(Long id) {
        AurumProductChange change = getChangeById(id);

        List<AurumProductChangeItem> items = changeItemMapper.selectList(
                new LambdaQueryWrapper<AurumProductChangeItem>()
                        .eq(AurumProductChangeItem::getChangeId, String.valueOf(id))
                        .orderByAsc(AurumProductChangeItem::getSortOrder));

        List<AurumProductChangeImpact> impacts = changeImpactMapper.selectList(
                new LambdaQueryWrapper<AurumProductChangeImpact>()
                        .eq(AurumProductChangeImpact::getChangeId, String.valueOf(id)));

        ChangeDetailVO vo = new ChangeDetailVO();
        vo.setChange(change);
        vo.setItems(items);
        vo.setImpact(impacts.isEmpty() ? null : impacts.get(0));
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(ChangeSaveRequest request, Long operatorId) {
        AurumProduct product = productMapper.selectById(request.getProductId());
        if (product == null) throw new BizException(ErrorCodeEnum.PRODUCT_NOT_EXIST);

        String now = ProductDateRangeUtils.nowStr();
        String opId = String.valueOf(operatorId);

        AurumProductChange change = new AurumProductChange();
        change.setChangeCode("CHG-" + UUID.randomUUID().toString().replace("-", ""));
        change.setProductId(product.getId().toString());
        change.setProductName(product.getProductName());
        change.setProductCode(product.getProductCode());
        change.setChangeType(request.getChangeType());
        change.setChangeLevel(StringUtils.hasText(request.getChangeLevel())
                ? request.getChangeLevel() : ChangeLevelEnum.NORMAL.getCode());
        change.setChangeField(request.getChangeField());
        change.setReason(request.getReason());
        change.setStatus(ChangeStatusEnum.DRAFT.getCode());
        // C 档：ChangeApplyStatusEnum.NOT_APPLIED.getCode()
        change.setApplyStatus(ChangeApplyStatusEnum.NOT_APPLIED.getCode());
        change.setCreatedBy(opId);
        change.setCreatedAt(now);
        change.setDeletedFlag(ProductConstants.LOGIC_NOT_DELETED_STR);
        change.setVersion(ProductConstants.INITIAL_VERSION);
        changeMapper.insert(change);

        saveItems(change.getId().toString(), request.getItems(), opId, now);
        saveImpact(change.getId().toString(), request.getImpact(), opId, now);
        return change.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, ChangeSaveRequest request, Long operatorId) {
        AurumProductChange change = getChangeById(id);

        if (!ChangeStatusEnum.DRAFT.getCode().equals(change.getStatus())
                && !ChangeStatusEnum.REJECTED.getCode().equals(change.getStatus())) {
            throw new BizException(ErrorCodeEnum.CHANGE_STATUS_NOT_EDITABLE);
        }
        if (!request.getProductId().toString().equals(change.getProductId())) {
            throw new BizException(ErrorCodeEnum.CHANGE_PRODUCT_CANNOT_CHANGE);
        }

        AurumProduct product = productMapper.selectById(request.getProductId());
        if (product == null) throw new BizException(ErrorCodeEnum.PRODUCT_NOT_EXIST);

        String now = ProductDateRangeUtils.nowStr();
        String opId = String.valueOf(operatorId);
        String changeId = id.toString();

        change.setProductName(product.getProductName());
        change.setProductCode(product.getProductCode());
        change.setChangeType(request.getChangeType());
        change.setChangeLevel(StringUtils.hasText(request.getChangeLevel())
                ? request.getChangeLevel() : ChangeLevelEnum.NORMAL.getCode());
        change.setChangeField(request.getChangeField());
        change.setReason(request.getReason());
        change.setUpdatedBy(opId);
        change.setUpdatedAt(now);
        changeMapper.updateById(change);

        changeItemMapper.delete(new LambdaQueryWrapper<AurumProductChangeItem>()
                .eq(AurumProductChangeItem::getChangeId, changeId));
        changeImpactMapper.delete(new LambdaQueryWrapper<AurumProductChangeImpact>()
                .eq(AurumProductChangeImpact::getChangeId, changeId));

        saveItems(changeId, request.getItems(), opId, now);
        saveImpact(changeId, request.getImpact(), opId, now);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        AurumProductChange change = getChangeById(id);
        if (!ChangeStatusEnum.DRAFT.getCode().equals(change.getStatus())) {
            throw new BizException(ErrorCodeEnum.CHANGE_STATUS_NOT_DELETABLE);
        }
        String changeId = id.toString();
        changeItemMapper.delete(new LambdaQueryWrapper<AurumProductChangeItem>()
                .eq(AurumProductChangeItem::getChangeId, changeId));
        changeImpactMapper.delete(new LambdaQueryWrapper<AurumProductChangeImpact>()
                .eq(AurumProductChangeImpact::getChangeId, changeId));
        changeMapper.deleteById(id);
    }

    /** M8 + M14：返回 SubmitResultVO；提交前检查是否已有 PENDING 实例 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public SubmitResultVO submit(Long id, Long flowId, Long operatorId) {
        AurumProductChange change = getChangeById(id);

        if (!ChangeStatusEnum.DRAFT.getCode().equals(change.getStatus())
                && !ChangeStatusEnum.REJECTED.getCode().equals(change.getStatus())) {
            throw new BizException(ErrorCodeEnum.CHANGE_STATUS_NOT_SUBMITTABLE);
        }

        // M14：检查是否已有进行中的审批实例（防止从 3.23.6 绕过 3.26.5 的统一检查）
        Long pendingCount = approvalInstanceMapper.selectCount(
                new LambdaQueryWrapper<AurumApprovalInstance>()
                        .eq(AurumApprovalInstance::getBizType, BizTypeEnum.CHANGE.getCode())
                        .eq(AurumApprovalInstance::getBizId, String.valueOf(id))
                        .eq(AurumApprovalInstance::getStatus, ApprovalStatusEnum.PENDING.getCode()));
        if (pendingCount != null && pendingCount > 0) {
            throw new BizException(ErrorCodeEnum.CHANGE_ALREADY_PENDING);
        }

        String title = "产品变更_" + change.getChangeCode();
        Long instanceId = approvalService.startApproval(BizTypeEnum.CHANGE.getCode(), change.getId(), title, flowId, operatorId);

        AurumApprovalInstance inst = approvalInstanceMapper.selectById(instanceId);

        change.setStatus(ChangeStatusEnum.PENDING.getCode());
        change.setApprovalInstanceId(String.valueOf(instanceId));
        change.setUpdatedBy(String.valueOf(operatorId));
        change.setUpdatedAt(ProductDateRangeUtils.nowStr());
        changeMapper.updateById(change);

        // v2.1：变更提交进入三维审批锁定（approval_status=PENDING + 阻断环节）
        productStateService.markChangePending(Long.valueOf(change.getProductId()), operatorId,
                "提交产品变更：" + change.getChangeCode());

        return SubmitResultVO.of(instanceId, inst == null ? null : inst.getInstanceCode());
    }

    /** M8：返回 versionId */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long apply(Long id, Long operatorId) {
        AurumProductChange change = getChangeById(id);

        if (!ChangeStatusEnum.APPROVED.getCode().equals(change.getStatus())) {
            throw new BizException(ErrorCodeEnum.CHANGE_STATUS_NOT_APPLICABLE);
        }
        if (!ChangeApplyStatusEnum.NOT_APPLIED.getCode().equals(change.getApplyStatus())) {
            throw new BizException(ErrorCodeEnum.CHANGE_ALREADY_APPLIED);
        }

        AurumProduct product = productMapper.selectById(Long.valueOf(change.getProductId()));
        if (product == null) throw new BizException(ErrorCodeEnum.PRODUCT_NOT_EXIST);

        List<AurumProductChangeItem> items = changeItemMapper.selectList(
                new LambdaQueryWrapper<AurumProductChangeItem>()
                        .eq(AurumProductChangeItem::getChangeId, String.valueOf(id)));
        List<AurumProductChangeImpact> impacts = changeImpactMapper.selectList(
                new LambdaQueryWrapper<AurumProductChangeImpact>()
                        .eq(AurumProductChangeImpact::getChangeId, String.valueOf(id)));
        AurumProductChangeImpact impact = impacts.isEmpty() ? null : impacts.get(0);

        // B8：仅 STATUS_CHANGE 类型走状态机断言（RATE_CHANGE / PARAM_CHANGE / FEE_CHANGE 不改产品状态）
        if (ChangeTypeEnum.STATUS_CHANGE.getCode().equals(change.getChangeType())) {
            for (AurumProductChangeItem item : items) {
                if ("productStatus".equals(item.getFieldName())) {
                    String from = item.getOldValue();
                    String to = item.getNewValue();
                    if (from != null && to != null && !from.isBlank() && !to.isBlank()) {
                        ProductStatusMachine.assertTransit(from, to);
                    }
                }
            }
        }

        Long versionId = productVersionService.createSnapshot(product, change, items, impact, operatorId);

        // C 档：ChangeApplyStatusEnum.APPLIED.getCode()
        change.setApplyStatus(ChangeApplyStatusEnum.APPLIED.getCode());
        change.setUpdatedBy(String.valueOf(operatorId));
        change.setUpdatedAt(ProductDateRangeUtils.nowStr());
        changeMapper.updateById(change);

        return versionId;
    }

    private AurumProductChange getChangeById(Long id) {
        AurumProductChange change = changeMapper.selectById(id);
        if (change == null) throw new BizException(ErrorCodeEnum.CHANGE_NOT_EXIST);
        return change;
    }

    private void saveItems(String changeId, List<ChangeSaveRequest.ChangeItem> items, String opId, String now) {
        if (CollectionUtils.isEmpty(items)) return;
        int index = 1;
        for (ChangeSaveRequest.ChangeItem item : items) {
            AurumProductChangeItem entity = new AurumProductChangeItem();
            entity.setChangeId(changeId);
            entity.setFieldName(item.getFieldName());
            entity.setFieldLabel(item.getFieldLabel());
            entity.setOldValue(item.getOldValue());
            entity.setNewValue(item.getNewValue());
            entity.setSortOrder(StringUtils.hasText(item.getSortOrder())
                    ? item.getSortOrder() : String.valueOf(index));
            entity.setCreatedBy(opId);
            entity.setCreatedAt(now);
            entity.setDeletedFlag(ProductConstants.LOGIC_NOT_DELETED_STR);
            entity.setVersion(ProductConstants.INITIAL_VERSION);
            changeItemMapper.insert(entity);
            index++;
        }
    }

    private void saveImpact(String changeId, ChangeSaveRequest.Impact impact, String opId, String now) {
        if (impact == null) return;
        AurumProductChangeImpact entity = new AurumProductChangeImpact();
        entity.setChangeId(changeId);
        entity.setAffectedCustomers(impact.getAffectedCustomers());
        entity.setAffectedAmount(impact.getAffectedAmount());
        entity.setImpactDesc(impact.getImpactDesc());
        entity.setEstimatedCompleteDate(impact.getEstimatedCompleteDate());
        entity.setCreatedBy(opId);
        entity.setCreatedAt(now);
        entity.setDeletedFlag(ProductConstants.LOGIC_NOT_DELETED_STR);
        entity.setVersion(ProductConstants.INITIAL_VERSION);
        changeImpactMapper.insert(entity);
    }
}
