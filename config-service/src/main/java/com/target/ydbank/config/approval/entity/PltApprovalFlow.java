package com.target.ydbank.config.approval.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.target.ydbank.iam.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * 审批流模板，对应 plt_approval_flow：同一模块同一业务类型仅允许一条启用中的模板（R-015）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("plt_approval_flow")
public class PltApprovalFlow extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 所属模块编码，数据按模块隔离 */
    private String moduleCode;

    /** 审批流编号，后端生成，前端不展示 */
    private String flowCode;

    /** 审批流名称 */
    private String flowName;

    /** 业务类型 */
    private String bizType;

    /** 标题模板固定前缀，含 ${bizTitle} 占位符 */
    private String titlePrefix;

    /** 标题模板自定义后缀 */
    private String titleSuffix;

    /** 流程说明 */
    private String flowDesc;

    /** 抄送人 userId 列表，英文逗号分隔 */
    private String ccUserIds;

    /** 状态：ENABLED-启用 / DISABLED-停用 */
    private String status;

    /** 备注 */
    private String remark;
}
