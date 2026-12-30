package com.target.ydbank.product.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 产品要素字段值：字段编码对齐产品类型字段定义，值统一以字符串提交。
 */
@Data
public class ProductFieldValueDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 字段编码 */
    @NotBlank(message = "字段编码不能为空")
    @Size(max = 64, message = "字段编码长度不能超过 64")
    private String fieldCode;

    /** 字段值 */
    @Size(max = 2000, message = "字段值长度不能超过 2000")
    private String fieldValue;
}
