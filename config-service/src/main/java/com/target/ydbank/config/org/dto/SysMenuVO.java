package com.target.ydbank.config.org.dto;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 菜单视图对象。
 */
@Data
public class SysMenuVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 菜单 ID */
    private Long id;

    /** 所属模块编码 */
    private String moduleCode;

    /** 上级菜单 ID */
    private Long parentId;

    /** 菜单编码 */
    private String menuCode;

    /** 菜单名称 */
    private String menuName;

    /** 菜单类型：CATALOG-目录 / PAGE-页面 / BUTTON-按钮 */
    private String menuType;

    /** 前端路由路径 */
    private String routePath;

    /** 前端组件路径 */
    private String component;

    /** 菜单图标 */
    private String icon;

    /** 是否显示：1-显示 / 0-隐藏 */
    private Integer visible;

    /** 建设状态：ENABLED-已建成 / BUILDING-建设中 */
    private String buildStatus;

    /** 排序号 */
    private Integer sortNo;

    /** 状态：ENABLED-启用 / DISABLED-停用 */
    private String status;

    /** 备注 */
    private String remark;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;

    /** 子菜单 */
    private List<SysMenuVO> children = new ArrayList<>();
}
