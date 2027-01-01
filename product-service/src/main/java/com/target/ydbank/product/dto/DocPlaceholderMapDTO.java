package com.target.ydbank.product.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 占位符映射请求：声明「结果字段 → 占位符」的对应关系（《产品中心》11.6）。
 * <p>
 * 结果字段必须来自模板取数逻辑解析出的结果字段清单，占位符全部完成映射后模板才可启用。
 */
@Data
public class DocPlaceholderMapDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 占位符编码 */
    @NotBlank(message = "占位符编码不能为空")
    @Size(max = 128, message = "占位符编码长度不能超过 128")
    private String placeholderCode;

    /** 映射的取数逻辑结果字段编码 */
    @NotBlank(message = "结果字段不能为空")
    @Size(max = 64, message = "结果字段编码长度不能超过 64")
    private String fieldCode;
}
