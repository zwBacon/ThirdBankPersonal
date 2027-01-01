package com.target.ydbank.config.approval.enums;

/**
 * 审批人解析方式，对应 plt_approval_node.resolver_type。
 * <p>
 * 依据《平台能力》10.1：仅保留「指定人」模式，审批人通过四级联动固定到具体用户。
 */
public enum NodeResolverType {

    /** 指定人：固定到具体用户，必须配置代理人 */
    SPECIFIED
}
