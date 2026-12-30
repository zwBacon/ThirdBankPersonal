package com.target.ydbank.config.approval.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 审批提交请求：业务模块保存数据后调用，标题前缀由模板拼接 bizTitle。
 */
@Data
public class SubmitDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 业务类型 */
    @NotBlank(message = "业务类型不能为空")
    @Size(max = 64, message = "业务类型长度不能超过 64")
    private String bizType;

    /** 业务对象 ID */
    @NotBlank(message = "业务对象 ID 不能为空")
    @Size(max = 64, message = "业务对象 ID 长度不能超过 64")
    private String bizId;

    /** 业务对象编号 */
    @Size(max = 128, message = "业务对象编号长度不能超过 128")
    private String bizNo;

    /** 业务标题，用于替换标题模板中的 ${bizTitle} */
    @NotBlank(message = "业务标题不能为空")
    @Size(max = 200, message = "业务标题长度不能超过 200")
    private String bizTitle;

    /** 紧急程度：NORMAL / IMPORTANT / URGENT，为空按普通 */
    @Pattern(regexp = "NORMAL|IMPORTANT|URGENT", message = "紧急程度取值非法")
    private String urgency;

    /** 备注 */
    @Size(max = 500, message = "备注长度不能超过 500")
    private String remark;

    /** 目标模块编码，仅内部契约调用时使用 */
    private String moduleCode;
}
