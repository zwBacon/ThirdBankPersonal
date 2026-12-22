package com.target.ufs.product.service.product;

import com.target.ufs.product.common.enums.ActionTypeEnum;
import com.target.ufs.product.common.statemachine.ProductThreeStateMachine;
import com.target.ufs.product.entity.product.AurumProduct;

/**
 * 产品三维状态服务：所有状态迁移的唯一入口。
 */
public interface ProductStateService {

    /** 应用一次状态迁移（含三维更新、阻断环节、审计） */
    void apply(Long productId, ProductThreeStateMachine.Event event, Long operatorId, String description);

    /** 审批中锁定守卫 */
    void assertNotPending(AurumProduct product);

    /** 动作合法性守卫（P5021） */
    void assertActionAllowed(AurumProduct product, ActionTypeEnum action);

    /** 审批通过回调（PRODUCT / PRODUCT_ISSUE / CHANGE / SHELF） */
    void onApproved(String bizType, String bizId, Long operatorId);

    /** 审批驳回回调 */
    void onRejected(String bizType, String bizId, Long operatorId);

    /** 渠道状态重算（渠道发布/取消后调用） */
    void recalcChannelStatus(Long productId);

    /** 变更类审批：进入审批锁定 */
    void markChangePending(Long productId, Long operatorId, String description);

    /** 审批提交：产品进入审批中并绑定审批实例编码 */
    void markApprovalPending(Long productId, String instanceCode, String blockingNode, Long operatorId);

    /** 审批撤回：产品退回草稿态并解绑审批实例 */
    void resetApproval(Long productId, Long operatorId, String description);
}
