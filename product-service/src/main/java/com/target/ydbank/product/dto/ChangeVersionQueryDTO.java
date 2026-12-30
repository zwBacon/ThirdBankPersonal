package com.target.ydbank.product.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/**
 * 产品变更历史查询条件。
 */
@Data
public class ChangeVersionQueryDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 产品 ID */
    @NotNull(message = "产品 ID 不能为空")
    private Long productId;

    /** 变更状态 */
    private String changeStatus;

    /** 页码 */
    @Min(value = 1, message = "页码从 1 开始")
    private Integer pageNum = 1;

    /** 每页条数 */
    @Min(value = 1, message = "每页至少 1 条")
    @Max(value = 200, message = "每页最多 200 条")
    private Integer pageSize = 20;
}
