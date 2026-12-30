package com.target.ydbank.product.support;

import com.target.ydbank.iam.core.contract.dto.ApprovalInstanceDTO;
import com.target.ydbank.iam.core.contract.dto.ApprovalSubmitCommand;

/**
 * 申报审批网关：屏蔽配置中心契约细节，便于申报流程与单元测试隔离。
 */
public interface ProductApprovalGateway {

    /**
     * 提交审批（申报或发行）。
     */
    ApprovalInstanceDTO submit(ApprovalSubmitCommand command, String idempotentKey);

    /**
     * 按业务类型查询产品最近一条审批实例，无实例返回 null。
     */
    ApprovalInstanceDTO getInstance(Long productId, String bizType);

    /**
     * 查询产品最近一条申报审批实例。
     */
    default ApprovalInstanceDTO getInstance(Long productId) {
        return getInstance(productId, ProductConstants.BIZ_TYPE_DECLARE);
    }

    /**
     * 是否存在启用中的申报审批模板。
     */
    boolean hasEnabledFlow();

    /**
     * 是否存在指定业务类型的启用审批模板。
     */
    default boolean hasEnabledFlow(String bizType) {
        return hasEnabledFlow();
    }

    /**
     * 台账手动提交待提交实例。
     */
    void manualSubmit(Long instanceId, String idempotentKey);
}
