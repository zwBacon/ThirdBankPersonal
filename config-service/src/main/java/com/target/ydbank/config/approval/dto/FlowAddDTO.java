package com.target.ydbank.config.approval.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 新增审批流模板请求：审批流编号由后端生成，标题前缀固定为 ${bizTitle}-。
 */
@Data
public class FlowAddDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 目标模块编码：产品中心显式传 PRODUCT，仅当当前用户模块范围覆盖时采纳 */
    @Size(max = 32, message = "模块编码长度不能超过 32")
    private String moduleCode;

    /** 审批流名称 */
    @NotBlank(message = "审批流名称不能为空")
    @Size(max = 128, message = "审批流名称长度不能超过 128")
    private String flowName;

    /** 业务类型 */
    @NotBlank(message = "业务类型不能为空")
    @Size(max = 64, message = "业务类型长度不能超过 64")
    private String bizType;

    /** 标题模板自定义后缀 */
    @Size(max = 128, message = "标题后缀长度不能超过 128")
    private String titleSuffix;

    /** 流程说明 */
    @Size(max = 500, message = "流程说明长度不能超过 500")
    private String flowDesc;

    /** 抄送人 userId 列表，英文逗号分隔 */
    @Size(max = 1000, message = "抄送人清单长度不能超过 1000")
    private String ccUserIds;

    /** 备注 */
    @Size(max = 500, message = "备注长度不能超过 500")
    private String remark;
}
