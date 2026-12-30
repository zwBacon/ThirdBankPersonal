package com.target.ydbank.product.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 占位符映射请求：声明取数来源与映射字段，映射完成后占位符才可启用模板。
 */
@Data
public class DocPlaceholderMapDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 占位符编码 */
    @NotBlank(message = "占位符编码不能为空")
    @Size(max = 128, message = "占位符编码长度不能超过 128")
    private String placeholderCode;

    /** 取数来源：SCRIPT-脚本字段 / FIELD-产品字段 / CONSTANT-常量 */
    @NotBlank(message = "取数来源不能为空")
    @Pattern(regexp = "SCRIPT|FIELD|CONSTANT", message = "取数来源只能为 SCRIPT、FIELD 或 CONSTANT")
    private String sourceType;

    /** 映射的字段编码；来源为 CONSTANT 时可为空 */
    @Size(max = 64, message = "字段编码长度不能超过 64")
    private String fieldCode;

    /** 默认值 */
    @Size(max = 255, message = "默认值长度不能超过 255")
    private String defaultValue;
}
