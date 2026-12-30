package com.target.ydbank.config.platform.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 字典项修改请求：仅可修改显示名、排序与备注，字典值不可修改（R-020）。
 */
@Data
public class DictItemUpdateDTO implements Serializable {

    private static final long serialVersionUID = 1L;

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

    /** 乐观锁版本号 */
    @NotNull(message = "版本号不能为空")
    private Integer version;
}
