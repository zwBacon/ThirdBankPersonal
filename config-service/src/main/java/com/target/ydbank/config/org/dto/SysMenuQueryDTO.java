package com.target.ydbank.config.org.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 菜单查询条件。
 */
@Data
public class SysMenuQueryDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 所属模块编码 */
    @NotBlank(message = "模块编码不能为空")
    @Size(max = 32, message = "模块编码长度不能超过 32")
    private String moduleCode;

    /** 菜单名称，模糊匹配 */
    @Size(max = 128, message = "菜单名称长度不能超过 128")
    private String menuName;

    /** 状态：ENABLED-启用 / DISABLED-停用 */
    @Pattern(regexp = "ENABLED|DISABLED", message = "状态只能为 ENABLED 或 DISABLED")
    private String status;

    /** 是否显示：1-显示 / 0-隐藏 */
    private Integer visible;
}
