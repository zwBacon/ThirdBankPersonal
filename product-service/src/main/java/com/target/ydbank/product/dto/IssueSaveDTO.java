package com.target.ydbank.product.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 发行信息保存请求：整表拆分为多个子表单，按字段分次保存，未提交字段保持原值。
 */
@Data
public class IssueSaveDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 本次保存的字段值清单 */
    @Valid
    @Size(max = 300, message = "字段值数量不能超过 300")
    private List<ProductFieldValueDTO> fields;

    /** 乐观锁版本号，可选 */
    private Integer version;
}
