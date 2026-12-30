package com.target.ydbank.config.org.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 菜单行数据：用户菜单树查询的中间载体，含父节点用于组装树。
 */
@Data
public class SysMenuRowVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 菜单 ID */
    private Long id;

    /** 上级菜单 ID */
    private Long parentId;

    /** 所属模块编码 */
    private String moduleCode;

    /** 菜单编码 */
    private String menuCode;

    /** 菜单名称 */
    private String menuName;

    /** 菜单类型：CATALOG / PAGE / BUTTON */
    private String menuType;

    /** 前端路由路径 */
    private String routePath;

    /** 前端组件路径 */
    private String component;

    /** 菜单图标 */
    private String icon;

    /** 是否显示：1-显示 / 0-隐藏 */
    private Integer visible;

    /** 建设状态：ENABLED / BUILDING */
    private String buildStatus;

    /** 排序号 */
    private Integer sortNo;
}
