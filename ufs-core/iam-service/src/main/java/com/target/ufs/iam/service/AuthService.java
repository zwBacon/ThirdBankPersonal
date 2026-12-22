package com.target.ufs.iam.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.target.ufs.common.core.exception.BizException;
import com.target.ufs.iam.common.CfgErrorCode;
import com.target.ufs.iam.dto.CfgRequests;
import com.target.ufs.iam.dto.CfgVO;
import com.target.ufs.iam.entity.*;
import com.target.ufs.iam.mapper.*;
import com.target.ufs.iam.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 认证与登录态装配。
 */
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserMapper userMapper;
    private final UserRoleMapper userRoleMapper;
    private final RoleMapper roleMapper;
    private final RolePermissionMapper rolePermissionMapper;
    private final PermissionMapper permissionMapper;
    private final AppMapper appMapper;
    private final MenuMapper menuMapper;
    private final OrgMapper orgMapper;
    private final DeptMapper deptMapper;
    private final JwtTokenProvider tokenProvider;
    private final BCryptPasswordEncoder passwordEncoder;

    @Value("${ufs.security.super-admin.username:AurumMG}")
    private String defaultSuperUsername;

    /** 「直接登录」：取初始化超级管理员，便于联调；按钮后续删除。 */
    public CfgVO.LoginVO directLogin() {
        UserEntity user = userMapper.selectOne(Wrappers.<UserEntity>lambdaQuery()
                .eq(UserEntity::getUsername, defaultSuperUsername));
        if (user == null) {
            throw new BizException(CfgErrorCode.NOT_FOUND);
        }
        return buildLogin(user);
    }

    public CfgVO.LoginVO login(CfgRequests.LoginRequest request) {
        UserEntity user = userMapper.selectOne(Wrappers.<UserEntity>lambdaQuery()
                .eq(UserEntity::getUsername, request.getUsername()));
        if (user == null || !passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new BizException(CfgErrorCode.LOGIN_FAILED);
        }
        if (!"ENABLED".equals(user.getStatus())) {
            throw new BizException(CfgErrorCode.USER_DISABLED);
        }
        return buildLogin(user);
    }

    public CfgVO.LoginVO me(String authorization) {
        Long userId = currentUserId(authorization);
        UserEntity user = userMapper.selectById(userId);
        if (user == null || !"ENABLED".equals(user.getStatus())) {
            throw new BizException(CfgErrorCode.UNAUTHORIZED);
        }
        return buildLogin(user);
    }

    public Long currentUserId(String authorization) {
        if (!StringUtils.hasText(authorization) || !authorization.startsWith("Bearer ")) {
            throw new BizException(CfgErrorCode.UNAUTHORIZED);
        }
        Long userId = tokenProvider.parseUserId(authorization.substring(7).trim());
        if (userId == null) {
            throw new BizException(CfgErrorCode.UNAUTHORIZED);
        }
        return userId;
    }

    public Long currentUserIdOrNull(String authorization) {
        if (!StringUtils.hasText(authorization) || !authorization.startsWith("Bearer ")) {
            return null;
        }
        return tokenProvider.parseUserId(authorization.substring(7).trim());
    }

    private CfgVO.LoginVO buildLogin(UserEntity user) {
        boolean superAdmin = Integer.valueOf(1).equals(user.getIsSuperAdmin());
        CfgVO.LoginVO vo = new CfgVO.LoginVO();
        vo.setToken(tokenProvider.generate(user.getId(), user.getUsername(), superAdmin));
        vo.setUserInfo(toUserInfo(user));

        List<String> roleCodes = roleCodes(user.getId());
        vo.setRoles(roleCodes);
        vo.setPermissions(permissionCodes(user.getId(), superAdmin, roleCodes));

        List<MenuEntity> allMenus = menuMapper.selectList(Wrappers.<MenuEntity>lambdaQuery()
                .eq(MenuEntity::getStatus, "ENABLED")
                .eq(MenuEntity::getVisible, 1)
                .orderByAsc(MenuEntity::getSortNo)
                .orderByAsc(MenuEntity::getId));

        Set<String> appCodesWithMenu = allMenus.stream()
                .map(MenuEntity::getAppCode)
                .collect(Collectors.toSet());

        List<AppEntity> apps = appMapper.selectList(Wrappers.<AppEntity>lambdaQuery()
                .eq(AppEntity::getStatus, "ENABLED")
                .eq(AppEntity::getVisible, 1)
                .orderByAsc(AppEntity::getSortNo));
        vo.setModules(apps.stream()
                .filter(app -> appCodesWithMenu.contains(app.getAppCode())
                        || "PLATFORM".equals(app.getAppCode()))
                .map(app -> {
                    CfgVO.ModuleVO module = new CfgVO.ModuleVO();
                    module.setAppCode(app.getAppCode());
                    module.setAppName(app.getAppName());
                    module.setIcon(app.getIcon());
                    module.setHomeRoute(app.getHomeRoute());
                    module.setSortNo(app.getSortNo());
                    return module;
                })
                .toList());

        Set<String> permissionSet = new HashSet<>(vo.getPermissions());
        boolean unlimited = permissionSet.contains("*");
        List<MenuEntity> visibleMenus = allMenus.stream()
                .filter(menu -> unlimited
                        || !StringUtils.hasText(menu.getPermissionCode())
                        || permissionSet.contains(menu.getPermissionCode()))
                .toList();
        vo.setMenus(buildTree(visibleMenus));
        return vo;
    }

    private CfgVO.UserInfoVO toUserInfo(UserEntity user) {
        CfgVO.UserInfoVO info = new CfgVO.UserInfoVO();
        info.setUserId(user.getId());
        info.setUsername(user.getUsername());
        info.setRealName(user.getRealName());
        info.setAppCode(user.getAppCode());
        info.setOrgId(user.getMainOrgId());
        info.setDeptId(user.getMainDeptId());
        info.setSuperAdmin(Integer.valueOf(1).equals(user.getIsSuperAdmin()));
        if (user.getMainOrgId() != null) {
            OrgEntity org = orgMapper.selectById(user.getMainOrgId());
            if (org != null) {
                info.setOrgName(org.getOrgName());
            }
        }
        if (user.getMainDeptId() != null) {
            DeptEntity dept = deptMapper.selectById(user.getMainDeptId());
            if (dept != null) {
                info.setDeptName(dept.getDeptName());
            }
        }
        return info;
    }

    private List<String> roleCodes(Long userId) {
        List<Long> roleIds = userRoleMapper.selectList(Wrappers.<UserRoleEntity>lambdaQuery()
                        .eq(UserRoleEntity::getUserId, userId))
                .stream().map(UserRoleEntity::getRoleId).toList();
        if (roleIds.isEmpty()) {
            return List.of();
        }
        return roleMapper.selectBatchIds(roleIds).stream().map(RoleEntity::getRoleCode).toList();
    }

    private List<String> permissionCodes(Long userId, boolean superAdmin, List<String> roleCodes) {
        if (superAdmin || roleCodes.contains("PLATFORM_SUPER_ADMIN")) {
            return List.of("*");
        }
        List<Long> roleIds = userRoleMapper.selectList(Wrappers.<UserRoleEntity>lambdaQuery()
                        .eq(UserRoleEntity::getUserId, userId))
                .stream().map(UserRoleEntity::getRoleId).toList();
        if (roleIds.isEmpty()) {
            return List.of();
        }
        return rolePermissionMapper.selectList(Wrappers.<RolePermissionEntity>lambdaQuery()
                        .in(RolePermissionEntity::getRoleId, roleIds))
                .stream()
                .map(RolePermissionEntity::getPermissionCode)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
    }

    private List<CfgVO.MenuVO> buildTree(List<MenuEntity> menus) {
        Map<String, CfgVO.MenuVO> nodes = new LinkedHashMap<>();
        for (MenuEntity menu : menus) {
            CfgVO.MenuVO node = new CfgVO.MenuVO();
            node.setId(menu.getId());
            node.setMenuCode(menu.getMenuCode());
            node.setMenuName(menu.getMenuName());
            node.setMenuType(menu.getMenuType());
            node.setAppCode(menu.getAppCode());
            node.setParentCode(menu.getParentCode());
            node.setRouteName(menu.getRouteName());
            node.setRoutePath(menu.getRoutePath());
            node.setComponent(menu.getComponent());
            node.setIcon(menu.getIcon());
            node.setPermissionCode(menu.getPermissionCode());
            node.setSortNo(menu.getSortNo());
            node.setVisible(menu.getVisible());
            nodes.put(menu.getMenuCode(), node);
        }
        List<CfgVO.MenuVO> roots = new ArrayList<>();
        for (MenuEntity menu : menus) {
            CfgVO.MenuVO node = nodes.get(menu.getMenuCode());
            String parentCode = menu.getParentCode();
            if (StringUtils.hasText(parentCode) && nodes.containsKey(parentCode)) {
                nodes.get(parentCode).getChildren().add(node);
            } else {
                roots.add(node);
            }
        }
        return roots;
    }
}
