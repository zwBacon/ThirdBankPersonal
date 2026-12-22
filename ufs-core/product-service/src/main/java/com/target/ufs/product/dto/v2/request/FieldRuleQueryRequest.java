package com.target.ufs.product.dto.v2.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.List;

/**
 * T03：字段规则查询入参（契约 §2.6）。
 */
@Data
public class FieldRuleQueryRequest {

    /** 产品类型（6 类产品类型码） */
    @NotBlank(message = "productType 不能为空")
    private String productType;

    /** 可选：仅返回指定字段；未知字段码返回 P01109 */
    private List<String> fieldCodes;

    /** 可选：仅返回指定步骤（如 identity / termAmount） */
    private List<String> steps;
}
