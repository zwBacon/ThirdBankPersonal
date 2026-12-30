package com.target.ydbank.config.org.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.target.ydbank.iam.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 菜单，对应 sys_menu：归属模块固定，模块内自关联树，禁止跨模块迁移（R-011）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_menu")
public class SysMenu extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 所属模块编码，创建后不可修改 */
    private String moduleCode;

    /** 上级菜单 ID，顶级菜单为空 */
    private Long parentId;

    /** 菜单编码，全局唯一 */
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
}
