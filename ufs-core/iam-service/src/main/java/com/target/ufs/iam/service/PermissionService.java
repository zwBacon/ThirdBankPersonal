package com.target.ufs.iam.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.common.core.exception.BizException;
import com.target.ufs.common.core.result.PageResult;
import com.target.ufs.iam.common.CfgErrorCode;
import com.target.ufs.iam.dto.CfgRequests;
import com.target.ufs.iam.entity.PermissionEntity;
import com.target.ufs.iam.entity.RolePermissionEntity;
import com.target.ufs.iam.mapper.PermissionMapper;
import com.target.ufs.iam.mapper.RolePermissionMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 权限管理（页面组件 / 按钮 / API 均为启动扫描结果）。
 */
@Service
@RequiredArgsConstructor
public class PermissionService {

    private final PermissionMapper permissionMapper;
    private final RolePermissionMapper rolePermissionMapper;

    public PageResult<PermissionEntity> page(int pageNum, int pageSize, String appCode, String permissionType,
                                             String keyword) {
        Page<PermissionEntity> page = new Page<>(pageNum, pageSize);
        permissionMapper.selectPage(page, Wrappers.<PermissionEntity>lambdaQuery()
                .eq(StringUtils.hasText(appCode), PermissionEntity::getAppCode, appCode)
                .eq(StringUtils.hasText(permissionType), PermissionEntity::getPermissionType, permissionType)
                .and(StringUtils.hasText(keyword), w -> w
                        .like(PermissionEntity::getPermissionName, keyword)
                        .or().like(PermissionEntity::getPermissionCode, keyword)
                        .or().like(PermissionEntity::getApiPath, keyword))
                .orderByAsc(PermissionEntity::getPermissionType)
                .orderByAsc(PermissionEntity::getSortNo)
                .orderByAsc(PermissionEntity::getId));
        return PageResult.of(page);
    }

    public List<PermissionEntity> list(String appCode, String permissionType) {
        return permissionMapper.selectList(Wrappers.<PermissionEntity>lambdaQuery()
                .eq(StringUtils.hasText(appCode), PermissionEntity::getAppCode, appCode)
                .eq(StringUtils.hasText(permissionType), PermissionEntity::getPermissionType, permissionType)
                .orderByAsc(PermissionEntity::getSortNo)
                .orderByAsc(PermissionEntity::getId));
    }

    public List<PermissionEntity> tree(String appCode) {
        List<PermissionEntity> all = list(appCode, null);
        Map<String, PermissionEntity> index = new LinkedHashMap<>();
        all.forEach(p -> index.put(p.getPermissionCode(), p));
        List<PermissionEntity> roots = new ArrayList<>();
        for (PermissionEntity permission : all) {
            if (StringUtils.hasText(permission.getParentCode())
                    && index.containsKey(permission.getParentCode())) {
                index.get(permission.getParentCode()).getChildren().add(permission);
            } else {
                roots.add(permission);
            }
        }
        return roots;
    }

    public PermissionEntity update(Long id, CfgRequests.PermissionUpdateRequest request) {
        PermissionEntity entity = require(id);
        if (StringUtils.hasText(request.getPermissionName())) {
            entity.setPermissionName(request.getPermissionName());
        }
        if (StringUtils.hasText(request.getStatus())) {
            entity.setStatus(request.getStatus());
        }
        if (request.getSortNo() != null) {
            entity.setSortNo(request.getSortNo());
        }
        if (request.getDescription() != null) {
            entity.setDescription(request.getDescription());
        }
        permissionMapper.updateById(entity);
        return entity;
    }

    public void delete(Long id) {
        require(id);
        Long refs = rolePermissionMapper.selectCount(Wrappers.<RolePermissionEntity>lambdaQuery()
                .eq(RolePermissionEntity::getPermissionId, id));
        if (refs > 0) {
            throw new BizException(CfgErrorCode.RULE, "权限已被角色引用，禁止删除");
        }
        permissionMapper.deleteById(id);
    }

    private PermissionEntity require(Long id) {
        PermissionEntity entity = permissionMapper.selectById(id);
        if (entity == null) {
            throw new BizException(CfgErrorCode.NOT_FOUND);
        }
        return entity;
    }
}
