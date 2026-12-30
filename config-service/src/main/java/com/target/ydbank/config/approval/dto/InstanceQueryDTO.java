package com.target.ydbank.config.approval.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 我提交的审批实例查询条件。
 */
@Data
public class InstanceQueryDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 页码，默认 1 */
    private Integer pageNum;

    /** 每页条数，默认 10 */
    private Integer pageSize;

    /** 实例状态 */
    private String status;

    /** 业务类型 */
    private String bizType;

    /** 目标模块编码，仅超级管理员可指定其他模块 */
    private String moduleCode;
}
