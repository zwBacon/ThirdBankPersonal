package com.target.ydbank.product.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 文档模板修改请求：模板编码与模板类型创建后不可修改。
 */
@Data
public class DocTemplateUpdateDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 模板名称 */
    @NotBlank(message = "模板名称不能为空")
    @Size(max = 128, message = "模板名称长度不能超过 128")
    private String templateName;

    /** 所属产品类型 ID，可空表示通用 */
    private Long prodTypeId;

    /** 取数脚本编码，仅可选择已注册脚本 */
    @Size(max = 128, message = "取数脚本编码长度不能超过 128")
    private String scriptCode;

    /** 脚本参数配置，JSON 格式 */
    @Size(max = 1000, message = "脚本参数长度不能超过 1000")
    private String scriptParams;

    /** 模板正文；传入即重新扫描占位符并重置映射 */
    private String content;

    /** 备注 */
    @Size(max = 500, message = "备注长度不能超过 500")
    private String remark;
}
