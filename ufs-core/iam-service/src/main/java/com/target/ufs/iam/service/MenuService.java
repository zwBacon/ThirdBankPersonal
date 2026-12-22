package com.target.ufs.iam.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.common.core.exception.BizException;
import com.target.ufs.common.core.result.PageResult;
import com.target.ufs.iam.common.CfgErrorCode;
import com.target.ufs.iam.dto.CfgRequests;
import com.target.ufs.iam.entity.MenuEntity;
import com.target.ufs.iam.mapper.MenuMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 菜单查询与维护（菜单主体由启动扫描生成，这里只允许调整展示属性）。
 */
@Service
@RequiredArgsConstructor
public class MenuService {

    private final MenuMapper menuMapper;

    public List<MenuEntity> list(String appCode) {
        return menuMapper.selectList(Wrappers.<MenuEntity>lambdaQuery()
                .eq(StringUtils.hasText(appCode), MenuEntity::getAppCode, appCode)
                .orderByAsc(MenuEntity::getSortNo)
                .orderByAsc(MenuEntity::getId));
    }

    public List<MenuEntity> tree(String appCode) {
        List<MenuEntity> all = list(appCode);
        Map<String, MenuEntity> index = new LinkedHashMap<>();
        all.forEach(m -> index.put(m.getMenuCode(), m));
        List<MenuEntity> roots = new ArrayList<>();
        for (MenuEntity menu : all) {
            if (StringUtils.hasText(menu.getParentCode()) && index.containsKey(menu.getParentCode())) {
                index.get(menu.getParentCode()).getChildren().add(menu);
            } else {
                roots.add(menu);
            }
        }
        return roots;
    }

    public PageResult<MenuEntity> page(int pageNum, int pageSize, String appCode, String keyword) {
        Page<MenuEntity> page = new Page<>(pageNum, pageSize);
        menuMapper.selectPage(page, Wrappers.<MenuEntity>lambdaQuery()
                .eq(StringUtils.hasText(appCode), MenuEntity::getAppCode, appCode)
                .and(StringUtils.hasText(keyword), w -> w
                        .like(MenuEntity::getMenuName, keyword)
                        .or().like(MenuEntity::getMenuCode, keyword)
                        .or().like(MenuEntity::getRouteName, keyword))
                .orderByAsc(MenuEntity::getAppCode)
                .orderByAsc(MenuEntity::getSortNo));
        return PageResult.of(page);
    }

    public MenuEntity update(Long id, CfgRequests.MenuUpdateRequest request) {
        MenuEntity entity = menuMapper.selectById(id);
        if (entity == null) {
            throw new BizException(CfgErrorCode.NOT_FOUND);
        }
        if (StringUtils.hasText(request.getMenuName())) {
            entity.setMenuName(request.getMenuName());
        }
        if (request.getSortNo() != null) {
            entity.setSortNo(request.getSortNo());
        }
        if (request.getVisible() != null) {
            entity.setVisible(request.getVisible());
        }
        if (StringUtils.hasText(request.getStatus())) {
            entity.setStatus(request.getStatus());
        }
        if (request.getIcon() != null) {
            entity.setIcon(request.getIcon());
        }
        menuMapper.updateById(entity);
        return entity;
    }
}
