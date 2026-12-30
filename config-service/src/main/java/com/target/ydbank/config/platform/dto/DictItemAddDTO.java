package com.target.ydbank.config.platform.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 字典项新增请求：value 创建后不可修改（R-020）。
 */
@Data
public class DictItemAddDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 所属字典类型 ID */
    @NotNull(message = "所属字典类型不能为空")
    private Long dictTypeId;

    /** 字典项编码 */
    @NotBlank(message = "字典项编码不能为空")
    @Size(max = 64, message = "字典项编码长度不能超过 64")
    private String itemCode;

    /** 字典值，创建后不可修改 */
    @NotBlank(message = "字典值不能为空")
    @Size(max = 128, message = "字典值长度不能超过 128")
    private String itemValue;

    /** 字典项显示名 */
    @NotBlank(message = "字典项显示名不能为空")
    @Size(max = 128, message = "字典项显示名长度不能超过 128")
    private String itemLabel;

    /** 排序号 */
    @Min(value = 0, message = "排序号不能为负数")
    private Integer sortNo;

    /** 备注 */
    @Size(max = 500, message = "备注长度不能超过 500")
    private String remark;
}
