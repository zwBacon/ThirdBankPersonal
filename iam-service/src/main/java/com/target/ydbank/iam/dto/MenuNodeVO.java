package com.target.ydbank.iam.dto;

import com.target.ydbank.iam.core.contract.dto.ConfigMenuNodeDTO;

import java.util.List;

/**
 * 可见菜单树节点，由配置中心按授权裁剪后透传。
 */
public record MenuNodeVO(
        Long id,
        String moduleCode,
        String menuCode,
        String menuName,
        String menuType,
        String routePath,
        String component,
        String icon,
        Integer visible,
        String buildStatus,
        Integer sortNo,
        List<MenuNodeVO> children) {

    public static MenuNodeVO from(ConfigMenuNodeDTO node) {
        List<MenuNodeVO> children = node.getChildren() == null
                ? List.of()
                : node.getChildren().stream().map(MenuNodeVO::from).toList();
        return new MenuNodeVO(node.getId(), node.getModuleCode(), node.getMenuCode(), node.getMenuName(),
                node.getMenuType(), node.getRoutePath(), node.getComponent(), node.getIcon(),
                node.getVisible(), node.getBuildStatus(), node.getSortNo(), children);
    }
}
