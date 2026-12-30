package com.target.ydbank.iam.core.contract.dto;

import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 配置中心菜单树节点契约对象，对应 sys_menu。
 * <p>
 * 登录响应中的可见菜单树由配置中心按用户权限裁剪后返回，iam-service 只做透传。
 */
@Data
public class ConfigMenuNodeDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 菜单 ID */
    private Long id;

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

    /** 子菜单 */
    private List<ConfigMenuNodeDTO> children = new ArrayList<>();
}
