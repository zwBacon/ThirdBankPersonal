package com.target.ydbank.config.org.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/**
 * 菜单排序项：批量调整同级菜单顺序。
 */
@Data
public class SysMenuSortDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 菜单 ID */
    @NotNull(message = "菜单 ID 不能为空")
    private Long id;

    /** 排序号 */
    @NotNull(message = "排序号不能为空")
    @Min(value = 0, message = "排序号不能为负数")
    private Integer sortNo;
}
