package com.target.ufs.product.service.v2.action;

/**
 * 动作处理器基类：只持有 {@link ActionSupport}，不写任何业务默认值。
 */
public abstract class AbstractActionHandler implements ActionHandler {

    protected final ActionSupport s;

    protected AbstractActionHandler(ActionSupport support) {
        this.s = support;
    }
}
