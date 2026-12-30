package com.target.ydbank.config.approval.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 审批流模板视图。
 */
@Data
public class FlowVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键 */
    private Long id;

    /** 所属模块编码 */
    private String moduleCode;

    /** 审批流编号，后端生成 */
    private String flowCode;

    /** 审批流名称 */
    private String flowName;

    /** 业务类型 */
    private String bizType;

    /** 标题固定前缀 */
    private String titlePrefix;

    /** 标题自定义后缀 */
    private String titleSuffix;

    /** 流程说明 */
    private String flowDesc;

    /** 抄送人 userId 列表 */
    private String ccUserIds;

    /** 状态 */
    private String status;

    /** 备注 */
    private String remark;

    /** 乐观锁版本号 */
    private Integer version;
}
