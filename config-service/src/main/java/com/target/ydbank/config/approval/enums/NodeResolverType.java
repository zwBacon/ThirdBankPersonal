package com.target.ydbank.config.approval.enums;

/**
 * 审批人解析方式，对应 plt_approval_node.resolver_type。
 */
public enum NodeResolverType {

    /** 按岗位解析：运行时按机构 + 部门 + 岗位取当前在岗人员 */
    POSITION,

    /** 指定人：固定到具体用户，必须配置代理人 */
    SPECIFIED
}
