package com.target.ydbank.product.support;

import com.target.ydbank.iam.core.contract.dto.ApprovalInstanceDTO;
import com.target.ydbank.product.entity.PrdProduct;
import com.target.ydbank.product.enums.ProductStatus;
import com.target.ydbank.product.mapper.PrdProductMapper;
import com.target.ydbank.product.service.ProductChangeService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

/**
 * 产品审批状态同步器：按最近审批实例状态自愈推进产品状态。
 * <p>
 * 配置中心审批引擎未定义回调契约，产品详情查询时按实例状态同步（见 docs/progress.md [待确认]）：
 * 申报/发行拒绝回到填写态、通过进入下一阶段、无模板落待审批、待审批手动提交后回到待审。
 * 全部流转使用状态条件更新（R-034）并遵循附录 B.1 状态机。
 */
@Component
public class ProductApprovalSynchronizer {

    /** 审批实例状态：审批中 */
    public static final String APPROVAL_APPROVING = "APPROVING";

    /** 审批实例状态：通过 */
    public static final String APPROVAL_APPROVED = "APPROVED";

    /** 审批实例状态：拒绝 */
    public static final String APPROVAL_REJECTED = "REJECTED";

    /** 审批实例状态：待提交（无可用模板） */
    public static final String APPROVAL_PENDING_SUBMIT = "PENDING_SUBMIT";

    private static final Logger log = LoggerFactory.getLogger(ProductApprovalSynchronizer.class);

    private final PrdProductMapper prdProductMapper;

    private final ProductApprovalGateway productApprovalGateway;

    private final ProductChangeService productChangeService;

    public ProductApprovalSynchronizer(PrdProductMapper prdProductMapper,
                                       ProductApprovalGateway productApprovalGateway,
                                       @Lazy ProductChangeService productChangeService) {
        this.prdProductMapper = prdProductMapper;
        this.productApprovalGateway = productApprovalGateway;
        this.productChangeService = productChangeService;
    }

    /**
     * 同步产品状态，返回最近审批实例；无需同步或审批服务不可用时返回 null。
     */
    public ApprovalInstanceDTO sync(PrdProduct product) {
        ProductStatus current = ProductStatus.parse(product.getProdStatus());
        if (current == null) {
            return null;
        }
        try {
            if (current == ProductStatus.DECLARE_PENDING || current == ProductStatus.PENDING_APPROVAL) {
                ApprovalInstanceDTO declare = productApprovalGateway.getInstance(product.getId(),
                        ProductConstants.BIZ_TYPE_DECLARE);
                if (declare != null) {
                    return apply(product, current, declare, ProductStatus.DECLARE_PENDING,
                            ProductStatus.DECLARE_APPROVED, ProductStatus.DRAFT);
                }
                ApprovalInstanceDTO issue = productApprovalGateway.getInstance(product.getId(),
                        ProductConstants.BIZ_TYPE_ISSUE);
                return issue == null ? null : apply(product, current, issue, ProductStatus.ISSUE_PENDING,
                        ProductStatus.ISSUE_APPROVED, ProductStatus.ISSUE_FILLING);
            }
            if (current == ProductStatus.ISSUE_PENDING) {
                ApprovalInstanceDTO issue = productApprovalGateway.getInstance(product.getId(),
                        ProductConstants.BIZ_TYPE_ISSUE);
                return issue == null ? null : apply(product, current, issue, ProductStatus.ISSUE_PENDING,
                        ProductStatus.ISSUE_APPROVED, ProductStatus.ISSUE_FILLING);
            }
            if (current == ProductStatus.CHANGING || current == ProductStatus.OFF_SHELF) {
                return productChangeService.syncApproval(product);
            }
            return null;
        } catch (RuntimeException ex) {
            log.warn("产品[{}]审批状态同步失败：{}", product.getId(), ex.getMessage());
            return null;
        }
    }

    /**
     * 审批实例状态映射到产品状态并条件更新。
     */
    private ApprovalInstanceDTO apply(PrdProduct product, ProductStatus current, ApprovalInstanceDTO instance,
                                      ProductStatus approvingStatus, ProductStatus approvedStatus,
                                      ProductStatus rejectedStatus) {
        ProductStatus target = switch (instance.getStatus() == null ? "" : instance.getStatus()) {
            case APPROVAL_APPROVED -> approvedStatus;
            case APPROVAL_REJECTED -> rejectedStatus;
            case APPROVAL_PENDING_SUBMIT -> ProductStatus.PENDING_APPROVAL;
            case APPROVAL_APPROVING -> approvingStatus;
            default -> null;
        };
        if (target != null && ProductStateMachine.canTransition(current, target)
                && prdProductMapper.casUpdateStatus(product.getId(), current.name(), target.name(), null,
                UserContextHolder.get()) > 0) {
            product.setProdStatus(target.name());
        }
        return instance;
    }
}
