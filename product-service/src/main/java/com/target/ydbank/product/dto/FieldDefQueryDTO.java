package com.target.ydbank.product.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

import java.io.Serializable;

/**
 * 产品字段定义查询条件。
 * <p>
 * 未指定 {@code defVersion} 时查询该产品类型的当前版本。
 */
@Data
public class FieldDefQueryDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 所属产品类型 ID */
    @NotNull(message = "产品类型 ID 不能为空")
    private Long prodTypeId;

    /** 字段定义版本号，为空表示当前版本 */
    private Integer defVersion;

    /** 所属阶段：DECLARE-申报 / ISSUE-发行 */
    @Pattern(regexp = "DECLARE|ISSUE", message = "所属阶段只能为 DECLARE 或 ISSUE")
    private String stage;

    /** 状态：ENABLED-启用 / DISABLED-停用 */
    @Pattern(regexp = "ENABLED|DISABLED", message = "状态只能为 ENABLED 或 DISABLED")
    private String status;
}
