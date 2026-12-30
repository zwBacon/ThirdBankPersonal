package com.target.ydbank.product.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.io.Serializable;

/**
 * 产品变更项：字段编码与新取值。
 */
@Data
public class ChangeItemDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 字段编码 */
    @NotBlank(message = "字段编码不能为空")
    private String fieldCode;

    /** 变更后取值 */
    private String fieldValue;
}
