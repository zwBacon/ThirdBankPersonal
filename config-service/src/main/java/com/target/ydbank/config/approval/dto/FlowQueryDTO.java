package com.target.ydbank.config.approval.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 审批流模板查询条件：模块隔离由数据范围拦截器自动追加，超管可显式指定模块。
 */
@Data
public class FlowQueryDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 审批流名称，模糊匹配 */
    private String flowName;

    /** 业务类型 */
    private String bizType;

    /** 状态：ENABLED / DISABLED */
    private String status;

    /** 目标模块编码，仅超级管理员可指定其他模块 */
    private String moduleCode;
}
