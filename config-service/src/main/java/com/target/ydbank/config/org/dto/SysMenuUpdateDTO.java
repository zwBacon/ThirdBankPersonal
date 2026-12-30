package com.target.ydbank.config.org.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 菜单修改请求。
 * <p>
 * 依据 R-011：所属模块创建后不可修改，跨模块迁移一律拒绝；上级菜单须与自身同模块。
 */
@Data
public class SysMenuUpdateDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 菜单名称 */
    @NotBlank(message = "菜单名称不能为空")
    @Size(max = 128, message = "菜单名称长度不能超过 128")
    private String menuName;

    /** 菜单编码，全局唯一 */
    @NotBlank(message = "菜单编码不能为空")
    @Size(max = 64, message = "菜单编码长度不能超过 64")
    private String menuCode;

    /** 所属模块编码，仅用于校验，提交值与创建时不一致即拒绝 */
    @Size(max = 32, message = "模块编码长度不能超过 32")
    private String moduleCode;

    /** 上级菜单 ID，顶级菜单为空 */
    private Long parentId;

    /** 菜单类型：CATALOG-目录 / PAGE-页面 / BUTTON-按钮 */
    @Pattern(regexp = "CATALOG|PAGE|BUTTON", message = "菜单类型只能为 CATALOG、PAGE 或 BUTTON")
    private String menuType;

    /** 前端路由路径 */
    @Size(max = 255, message = "路由路径长度不能超过 255")
    private String routePath;

    /** 前端组件路径 */
    @Size(max = 255, message = "组件路径长度不能超过 255")
    private String component;

    /** 菜单图标 */
    @Size(max = 64, message = "图标长度不能超过 64")
    private String icon;

    /** 是否显示：1-显示 / 0-隐藏 */
    @Min(value = 0, message = "是否显示只能为 0 或 1")
    @Max(value = 1, message = "是否显示只能为 0 或 1")
    private Integer visible;

    /** 建设状态：ENABLED-已建成 / BUILDING-建设中 */
    @Pattern(regexp = "ENABLED|BUILDING", message = "建设状态只能为 ENABLED 或 BUILDING")
    private String buildStatus;

    /** 排序号 */
    @Min(value = 0, message = "排序号不能为负数")
    private Integer sortNo;

    /** 备注 */
    @Size(max = 500, message = "备注长度不能超过 500")
    private String remark;

    /** 乐观锁版本号 */
    @NotNull(message = "版本号不能为空")
    private Integer version;
}
