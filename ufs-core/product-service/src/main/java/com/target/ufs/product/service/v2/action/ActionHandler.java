package com.target.ufs.product.service.v2.action;

import com.target.ufs.product.common.enums.ProductActionCodeEnum;

/**
 * 动作处理器：一个 actionCode 一个实现。
 *
 * <p>实现方只写业务分支，事务/幂等/审计/事件由 {@link ActionExecutor} 统一包裹。</p>
 */
public interface ActionHandler {

    ProductActionCodeEnum action();

    ActionResponse handle(ActionRequest request);
}
