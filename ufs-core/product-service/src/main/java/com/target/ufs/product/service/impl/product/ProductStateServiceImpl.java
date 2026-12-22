package com.target.ufs.product.service.impl.product;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.target.ufs.common.core.exception.BizException;
import com.target.ufs.product.common.constants.ProductStateConstants;
import com.target.ufs.product.common.enums.*;
import com.target.ufs.product.common.statemachine.ProductThreeStateMachine;
import com.target.ufs.product.common.util.ProductDateRangeUtils;
import com.target.ufs.product.entity.channel.AurumProductChannelPublish;
import com.target.ufs.product.entity.product.AurumProduct;
import com.target.ufs.product.entity.shelf.AurumProductShelf;
import com.target.ufs.product.mapper.channel.AurumProductChannelPublishMapper;
import com.target.ufs.product.mapper.product.AurumProductMapper;
import com.target.ufs.product.mapper.shelf.AurumProductShelfMapper;
import com.target.ufs.product.service.audit.AuditLogService;
import com.target.ufs.product.service.product.ProductStateService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class ProductStateServiceImpl implements ProductStateService {

    private final AurumProductMapper productMapper;
    private final AurumProductChannelPublishMapper channelPublishMapper;
    private final AurumProductShelfMapper shelfMapper;
    private final AuditLogService auditLogService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void apply(Long productId, ProductThreeStateMachine.Event event, Long operatorId, String description) {
        AurumProduct p = require(productId);
        ProductThreeStateMachine.State next = ProductThreeStateMachine.next(
                event, p.getLifecycleStage(), p.getApprovalStatus(), p.getChannelStatus());

        p.setLifecycleStage(next.lifecycleStage());
        p.setApprovalStatus(next.approvalStatus());
        p.setChannelStatus(next.channelStatus());
        p.setProductStatus(legacyStatus(event));
        p.setBlockingNode(blockingNode(event));
        p.setLastOperatedAt(ProductDateRangeUtils.nowStr());
        p.setUpdatedBy(String.valueOf(operatorId));
        p.setUpdatedAt(ProductDateRangeUtils.nowStr());
        if (productMapper.updateById(p) == 0) {
            throw new BizException(ErrorCodeEnum.PRODUCT_VERSION_CONFLICT);
        }
        auditLogService.appendUpdate(BizTypeEnum.PRODUCT.getCode(), String.valueOf(productId),
                String.valueOf(operatorId), ProductDateRangeUtils.nowStr(), description);
    }

    @Override
    public void assertNotPending(AurumProduct product) {
        ProductThreeStateMachine.assertNotPending(product.getApprovalStatus());
    }

    @Override
    public void assertActionAllowed(AurumProduct product, ActionTypeEnum action) {
        if (!ProductThreeStateMachine.allowedActions(
                product.getLifecycleStage(), product.getApprovalStatus(), product.getChannelStatus())
                .contains(action.getCode())) {
            throw new BizException(ErrorCodeEnum.PRODUCT_ACTION_NOT_ALLOWED, action.getDesc());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void onApproved(String bizType, String bizId, Long operatorId) {
        switch (bizType) {
            case "PRODUCT" -> apply(toLong(bizId), ProductThreeStateMachine.Event.APPROVE_RESEARCH,
                    operatorId, "研发准入审批通过");
            case "PRODUCT_ISSUE" -> apply(toLong(bizId), ProductThreeStateMachine.Event.APPROVE_ISSUE,
                    operatorId, "发行准入审批通过");
            case "CHANGE" -> {
                AurumProduct p = require(toLong(bizId));
                if (LifecycleStageEnum.IN_FORCE.getCode().equals(p.getLifecycleStage())) {
                    apply(p.getId(), ProductThreeStateMachine.Event.CHANGE_REPUBLISH, operatorId, "变更审批通过并重新上架");
                } else {
                    p.setApprovalStatus(ApprovalStatusEnum.APPROVED.getCode());
                    p.setBlockingNode(null);
                    p.setLastOperatedAt(ProductDateRangeUtils.nowStr());
                    p.setUpdatedBy(String.valueOf(operatorId));
                    p.setUpdatedAt(ProductDateRangeUtils.nowStr());
                    productMapper.updateById(p);
                }
            }
            case "SHELF" -> {
                AurumProductShelf shelf = shelfMapper.selectById(bizId);
                if (shelf != null && StringUtils.hasText(shelf.getProductId())) {
                    apply(toLong(shelf.getProductId()), ProductThreeStateMachine.Event.ON_SHELF,
                            operatorId, "上架审批通过");
                }
            }
            default -> {
                // FEE 等业务不驱动产品状态
            }
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void onRejected(String bizType, String bizId, Long operatorId) {
        switch (bizType) {
            case "PRODUCT" -> apply(toLong(bizId), ProductThreeStateMachine.Event.REJECT_RESEARCH,
                    operatorId, "研发准入审批驳回");
            case "PRODUCT_ISSUE" -> apply(toLong(bizId), ProductThreeStateMachine.Event.REJECT_ISSUE,
                    operatorId, "发行准入审批驳回");
            case "CHANGE" -> {
                AurumProduct p = require(toLong(bizId));
                p.setApprovalStatus(ApprovalStatusEnum.APPROVED.getCode());
                p.setBlockingNode(null);
                p.setLastOperatedAt(ProductDateRangeUtils.nowStr());
                p.setUpdatedBy(String.valueOf(operatorId));
                p.setUpdatedAt(ProductDateRangeUtils.nowStr());
                productMapper.updateById(p);
            }
            default -> {
                // SHELF 驳回 / FEE 驳回不影响产品三维
            }
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void recalcChannelStatus(Long productId) {
        AurumProduct p = require(productId);
        if (ProductThreeStateMachine.isPending(p.getApprovalStatus())) return;
        if (!LifecycleStageEnum.ON_SALE.getCode().equals(p.getLifecycleStage())
                && !LifecycleStageEnum.IN_FORCE.getCode().equals(p.getLifecycleStage())) return;

        Long published = channelPublishMapper.selectCount(new LambdaQueryWrapper<AurumProductChannelPublish>()
                .eq(AurumProductChannelPublish::getProductId, String.valueOf(productId))
                .eq(AurumProductChannelPublish::getPublishFlag, BoolStrEnum.TRUE.getCode()));
        String target = (published != null && published > 0)
                ? ChannelStatusEnum.LISTED.getCode() : ChannelStatusEnum.UNLISTED.getCode();
        if (!target.equals(p.getChannelStatus())) {
            p.setChannelStatus(target);
            p.setLastOperatedAt(ProductDateRangeUtils.nowStr());
            productMapper.updateById(p);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void markApprovalPending(Long productId, String instanceCode, String blockingNode, Long operatorId) {
        AurumProduct p = require(productId);
        boolean issueStage = LifecycleStageEnum.ISSUE_PREPARING.getCode().equals(p.getLifecycleStage());
        ProductThreeStateMachine.Event event = issueStage
                ? ProductThreeStateMachine.Event.SUBMIT_ISSUE
                : ProductThreeStateMachine.Event.SUBMIT_RESEARCH;
        ProductThreeStateMachine.State next = ProductThreeStateMachine.next(
                event, p.getLifecycleStage(), p.getApprovalStatus(), p.getChannelStatus());

        p.setLifecycleStage(next.lifecycleStage());
        p.setApprovalStatus(next.approvalStatus());
        p.setChannelStatus(next.channelStatus());
        p.setProductStatus(legacyStatus(event));
        p.setBlockingNode(blockingNode);
        p.setCurrentApprovalId(instanceCode);
        p.setLastOperatedAt(ProductDateRangeUtils.nowStr());
        p.setUpdatedBy(String.valueOf(operatorId));
        p.setUpdatedAt(ProductDateRangeUtils.nowStr());
        if (productMapper.updateById(p) == 0) {
            throw new BizException(ErrorCodeEnum.PRODUCT_VERSION_CONFLICT);
        }
        auditLogService.appendUpdate(BizTypeEnum.PRODUCT.getCode(), String.valueOf(productId),
                String.valueOf(operatorId), ProductDateRangeUtils.nowStr(), "提交审批：" + instanceCode);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void resetApproval(Long productId, Long operatorId, String description) {
        AurumProduct p = require(productId);
        LifecycleStageEnum stage = LifecycleStageEnum.of(p.getLifecycleStage());
        if (stage == LifecycleStageEnum.RESEARCH_PENDING || stage == LifecycleStageEnum.RESEARCH_ADMISSION) {
            p.setLifecycleStage(LifecycleStageEnum.RESEARCH_ADMISSION.getCode());
            p.setProductStatus(ProductStatusEnum.DRAFT.getCode());
        }
        p.setApprovalStatus(ApprovalStatusEnum.DRAFT.getCode());
        p.setBlockingNode(null);
        p.setCurrentApprovalId(null);
        p.setLastOperatedAt(ProductDateRangeUtils.nowStr());
        p.setUpdatedBy(String.valueOf(operatorId));
        p.setUpdatedAt(ProductDateRangeUtils.nowStr());
        if (productMapper.updateById(p) == 0) {
            throw new BizException(ErrorCodeEnum.PRODUCT_VERSION_CONFLICT);
        }
        auditLogService.appendUpdate(BizTypeEnum.PRODUCT.getCode(), String.valueOf(productId),
                String.valueOf(operatorId), ProductDateRangeUtils.nowStr(), description);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void markChangePending(Long productId, Long operatorId, String description) {
        AurumProduct p = require(productId);
        if (ProductThreeStateMachine.isPending(p.getApprovalStatus())) {
            throw new BizException(ErrorCodeEnum.PRODUCT_APPROVAL_LOCKED);
        }
        p.setApprovalStatus(ApprovalStatusEnum.PENDING.getCode());
        p.setBlockingNode("待变更审批");
        p.setLastOperatedAt(ProductDateRangeUtils.nowStr());
        p.setUpdatedBy(String.valueOf(operatorId));
        p.setUpdatedAt(ProductDateRangeUtils.nowStr());
        productMapper.updateById(p);
        auditLogService.appendUpdate(BizTypeEnum.CHANGE.getCode(), String.valueOf(productId),
                String.valueOf(operatorId), ProductDateRangeUtils.nowStr(), description);
    }

    private AurumProduct require(Long productId) {
        AurumProduct p = productMapper.selectById(productId);
        if (p == null) throw new BizException(ErrorCodeEnum.PRODUCT_NOT_EXIST);
        return p;
    }

    private Long toLong(String id) {
        try {
            return Long.valueOf(id);
        } catch (NumberFormatException e) {
            throw new BizException(ErrorCodeEnum.PRODUCT_NOT_EXIST);
        }
    }

    private String legacyStatus(ProductThreeStateMachine.Event event) {
        return switch (event) {
            case CREATE -> ProductStatusEnum.DRAFT.getCode();
            case SUBMIT_RESEARCH -> ProductStatusEnum.PENDING_REVIEW.getCode();
            case APPROVE_RESEARCH -> ProductStatusEnum.REVIEWED.getCode();
            case REJECT_RESEARCH -> ProductStatusEnum.DRAFT.getCode();
            case SUBMIT_ISSUE -> ProductStatusEnum.PENDING_ISSUE.getCode();
            case APPROVE_ISSUE, ON_SHELF, CHANGE_REPUBLISH -> ProductStatusEnum.ON_SALE.getCode();
            case REJECT_ISSUE -> ProductStatusEnum.REVIEWED.getCode();
            case OFF_SHELF -> ProductStatusEnum.OFF_SHELF.getCode();
            case TERMINATE -> ProductStatusEnum.ARCHIVED.getCode();
        };
    }

    private String blockingNode(ProductThreeStateMachine.Event event) {
        return switch (event) {
            case SUBMIT_RESEARCH -> ProductStateConstants.BLOCKING_RESEARCH_APPROVAL;
            case SUBMIT_ISSUE -> ProductStateConstants.BLOCKING_ISSUE_APPROVAL;
            case APPROVE_RESEARCH, REJECT_RESEARCH, APPROVE_ISSUE, REJECT_ISSUE,
                    ON_SHELF, OFF_SHELF, CHANGE_REPUBLISH, TERMINATE, CREATE -> null;
        };
    }
}
