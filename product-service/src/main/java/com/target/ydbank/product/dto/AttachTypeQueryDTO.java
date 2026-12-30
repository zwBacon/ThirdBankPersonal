package com.target.ydbank.product.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

import java.io.Serializable;

/**
 * 产品附件类型查询条件。
 */
@Data
public class AttachTypeQueryDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 所属产品类型 ID */
    @NotNull(message = "产品类型 ID 不能为空")
    private Long prodTypeId;

    /** 状态：ENABLED-启用 / DISABLED-停用 */
    @Pattern(regexp = "ENABLED|DISABLED", message = "状态只能为 ENABLED 或 DISABLED")
    private String status;
}
