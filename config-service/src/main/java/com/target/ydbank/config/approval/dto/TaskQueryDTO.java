package com.target.ydbank.config.approval.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 待审批任务查询条件：默认视图为「待我审批」。
 */
@Data
public class TaskQueryDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 页码，默认 1 */
    private Integer pageNum;

    /** 每页条数，默认 10 */
    private Integer pageSize;

    /** 任务状态 */
    private String status;

    /** 紧急程度 */
    private String urgency;

    /** 目标模块编码，仅超级管理员可指定其他模块 */
    private String moduleCode;
}
