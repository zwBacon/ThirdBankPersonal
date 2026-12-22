package com.target.ufs.iam.startup;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.target.ufs.iam.entity.*;
import com.target.ufs.iam.mapper.*;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.ApplicationContext;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.io.InputStream;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 启动扫描器：
 * 1. 兜底初始化超级管理员（幂等）；
 * 2. 扫描 menu-manifest.json 生成菜单与页面权限；
 * 3. 扫描 Spring MVC 映射生成后端 API 权限；
 * 4. 为超管与各业务中心管理员/操作员授予权限。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class StartupScanRunner implements ApplicationRunner {

    private static final String MENU_SOURCE_SCAN = "SCAN";
    private static final String STATUS_ENABLED = "ENABLED";
    private static final String STATUS_DISABLED = "DISABLED";

    private final MenuMapper menuMapper;
    private final PermissionMapper permissionMapper;
    private final RoleMapper roleMapper;
    private final RolePermissionMapper rolePermissionMapper;
    private final UserMapper userMapper;
    private final UserRoleMapper userRoleMapper;
    private final ObjectMapper objectMapper;
    private final BCryptPasswordEncoder passwordEncoder;
    private final ApplicationContext applicationContext;

    @Value("${ufs.security.super-admin.username:AurumMG}")
    private String superUsername;

    @Value("${ufs.security.super-admin.password:B9JHji$Hsx7127%T}")
    private String superPassword;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        try {
            ensureSuperAdmin();
            Set<String> menuCodes = scanMenus();
            Set<String> apiCodes = scanApiPermissions();
            grantPermissions();
            log.info("配置中心启动扫描完成：菜单 {} 个，API 权限 {} 个", menuCodes.size(), apiCodes.size());
        } catch (Exception e) {
            log.error("配置中心启动扫描失败，请确认已执行 sql/01、02 脚本", e);
        }
    }

    /* ==================== 超级管理员 ==================== */

    private void ensureSuperAdmin() {
        UserEntity user = userMapper.selectOne(Wrappers.<UserEntity>lambdaQuery()
                .eq(UserEntity::getUsername, superUsername));
        if (user == null) {
            user = new UserEntity();
            user.setUserCode("U-" + superUsername.toUpperCase());
            user.setUsername(superUsername);
            user.setRealName("系统超级管理员");
            user.setPasswordHash(passwordEncoder.encode(superPassword));
            user.setAppCode("PLATFORM");
            user.setStatus(STATUS_ENABLED);
            user.setIsSuperAdmin(1);
            user.setMainOrgId(1L);
            user.setMainDeptId(100L);
            user.setEmployeeNo("A0001");
            user.setRemark("启动扫描初始化超级管理员");
            userMapper.insert(user);
        } else {
            boolean changed = false;
            if (!passwordEncoder.matches(superPassword, user.getPasswordHash())) {
                user.setPasswordHash(passwordEncoder.encode(superPassword));
                changed = true;
            }
            if (!Integer.valueOf(1).equals(user.getIsSuperAdmin())) {
                user.setIsSuperAdmin(1);
                changed = true;
            }
            if (!STATUS_ENABLED.equals(user.getStatus())) {
                user.setStatus(STATUS_ENABLED);
                changed = true;
            }
            if (changed) {
                userMapper.updateById(user);
            }
        }

        RoleEntity role = roleMapper.selectOne(Wrappers.<RoleEntity>lambdaQuery()
                .eq(RoleEntity::getRoleCode, "PLATFORM_SUPER_ADMIN"));
        if (role == null) {
            role = new RoleEntity();
            role.setRoleCode("PLATFORM_SUPER_ADMIN");
            role.setRoleName("超级管理员");
            role.setRoleCategory("SYSTEM");
            role.setAppCode("PLATFORM");
            role.setDataScope("ALL");
            role.setStatus(STATUS_ENABLED);
            role.setDescription("平台超级管理员，拥有全部业务中心无限权限");
            role.setSortNo(1);
            roleMapper.insert(role);
        }

        Long userId = user.getId();
        Long roleId = role.getId();
        Long count = userRoleMapper.selectCount(Wrappers.<UserRoleEntity>lambdaQuery()
                .eq(UserRoleEntity::getUserId, userId)
                .eq(UserRoleEntity::getRoleId, roleId));
        if (count == 0) {
            UserRoleEntity link = new UserRoleEntity();
            link.setUserId(userId);
            link.setRoleId(roleId);
            userRoleMapper.insert(link);
        }
    }

    /* ==================== 菜单 + 页面权限 ==================== */

    private Set<String> scanMenus() throws Exception {
        MenuManifest manifest;
        try (InputStream in = new ClassPathResource("menu/menu-manifest.json").getInputStream()) {
            manifest = objectMapper.readValue(in, MenuManifest.class);
        }
        if (manifest == null || manifest.getMenus() == null) {
            return Set.of();
        }

        Set<String> codes = new HashSet<>();
        for (MenuManifest.Item item : manifest.getMenus()) {
            codes.add(item.getMenuCode());
            upsertMenu(item);
            if (StringUtils.hasText(item.getPermissionCode())) {
                upsertPagePermission(item);
            }
        }

        // 清理已从清单移除的扫描菜单与页面权限
        menuMapper.selectList(Wrappers.<MenuEntity>lambdaQuery()
                        .eq(MenuEntity::getSource, MENU_SOURCE_SCAN))
                .stream()
                .filter(menu -> !codes.contains(menu.getMenuCode()))
                .forEach(menu -> {
                    menu.setStatus(STATUS_DISABLED);
                    menu.setVisible(0);
                    menuMapper.updateById(menu);
                });

        permissionMapper.selectList(Wrappers.<PermissionEntity>lambdaQuery()
                        .eq(PermissionEntity::getPermissionType, "PAGE")
                        .eq(PermissionEntity::getSource, MENU_SOURCE_SCAN))
                .stream()
                .filter(permission -> !codes.contains(permission.getModuleCode()))
                .forEach(permission -> {
                    permission.setStatus(STATUS_DISABLED);
                    permissionMapper.updateById(permission);
                });
        return codes;
    }

    private void upsertMenu(MenuManifest.Item item) {
        MenuEntity entity = menuMapper.selectOne(Wrappers.<MenuEntity>lambdaQuery()
                .eq(MenuEntity::getMenuCode, item.getMenuCode()));
        if (entity == null) {
            entity = new MenuEntity();
            entity.setMenuCode(item.getMenuCode());
            entity.setSource(MENU_SOURCE_SCAN);
            entity.setCreatedTime(null);
        }
        entity.setMenuName(item.getMenuName());
        entity.setMenuType(item.getMenuType());
        entity.setAppCode(item.getAppCode());
        entity.setParentCode(item.getParentCode());
        entity.setRouteName(item.getRouteName());
        entity.setRoutePath(item.getRoutePath());
        entity.setComponent(item.getComponent());
        entity.setIcon(item.getIcon());
        entity.setPermissionCode(item.getPermissionCode());
        entity.setSortNo(item.getSortNo() == null ? 0 : item.getSortNo());
        if (entity.getVisible() == null) {
            entity.setVisible(1);
        }
        entity.setStatus(STATUS_ENABLED);
        if (entity.getId() == null) {
            menuMapper.insert(entity);
        } else {
            menuMapper.updateById(entity);
        }
    }

    private void upsertPagePermission(MenuManifest.Item item) {
        PermissionEntity entity = permissionMapper.selectOne(Wrappers.<PermissionEntity>lambdaQuery()
                .eq(PermissionEntity::getPermissionCode, item.getPermissionCode()));
        if (entity == null) {
            entity = new PermissionEntity();
            entity.setPermissionCode(item.getPermissionCode());
            entity.setPermissionType("PAGE");
            entity.setSource(MENU_SOURCE_SCAN);
        }
        entity.setPermissionName(item.getMenuName());
        entity.setAppCode(item.getAppCode());
        entity.setModuleCode(item.getMenuCode());
        entity.setRoutePath(item.getRoutePath());
        entity.setComponentPath(item.getComponent());
        entity.setResourcePath(item.getRoutePath());
        entity.setStatus(STATUS_ENABLED);
        entity.setSortNo(item.getSortNo() == null ? 0 : item.getSortNo());
        entity.setDescription("页面组件：" + item.getComponent());
        if (entity.getId() == null) {
            permissionMapper.insert(entity);
        } else {
            permissionMapper.updateById(entity);
        }
    }

    /* ==================== API 权限 ==================== */

    private Set<String> scanApiPermissions() {
        RequestMappingHandlerMapping mapping = applicationContext.getBean(
                "requestMappingHandlerMapping", RequestMappingHandlerMapping.class);
        Map<RequestMappingInfo, HandlerMethod> handlers = mapping.getHandlerMethods();
        Set<String> scanned = new HashSet<>();

        for (Map.Entry<RequestMappingInfo, HandlerMethod> entry : handlers.entrySet()) {
            RequestMappingInfo info = entry.getKey();
            HandlerMethod handler = entry.getValue();
            Set<String> patterns = info.getPathPatternsCondition() == null
                    ? Set.of()
                    : info.getPathPatternsCondition().getPatternValues();
            Set<RequestMethod> methods = info.getMethodsCondition().getMethods();
            if (patterns.isEmpty() || methods.isEmpty()) {
                continue;
            }
            for (String pattern : patterns) {
                if (pattern.startsWith("/error") || pattern.startsWith("/actuator")
                        || pattern.startsWith("/v3/api-docs") || pattern.startsWith("/swagger")) {
                    continue;
                }
                for (RequestMethod method : methods) {
                    String code = "api:" + method.name() + ":" + pattern;
                    scanned.add(code);
                    upsertApiPermission(code, method.name(), pattern, handler);
                }
            }
        }

        permissionMapper.selectList(Wrappers.<PermissionEntity>lambdaQuery()
                        .eq(PermissionEntity::getPermissionType, "API")
                        .eq(PermissionEntity::getSource, MENU_SOURCE_SCAN))
                .stream()
                .filter(permission -> !scanned.contains(permission.getPermissionCode()))
                .forEach(permission -> {
                    permission.setStatus(STATUS_DISABLED);
                    permissionMapper.updateById(permission);
                });
        return scanned;
    }

    private void upsertApiPermission(String code, String httpMethod, String pattern, HandlerMethod handler) {
        PermissionEntity entity = permissionMapper.selectOne(Wrappers.<PermissionEntity>lambdaQuery()
                .eq(PermissionEntity::getPermissionCode, code));
        boolean newEntity = entity == null;
        if (newEntity) {
            entity = new PermissionEntity();
            entity.setPermissionCode(code);
            entity.setPermissionType("API");
            entity.setSource(MENU_SOURCE_SCAN);
        }
        String appCode = pattern.startsWith("/auth") ? "PLATFORM" : "CONFIG";
        String moduleCode = pattern.startsWith("/") && pattern.length() > 1
                ? pattern.substring(1).split("/")[0] : "root";
        entity.setPermissionName(handler.getBeanType().getSimpleName() + "#" + handler.getMethod().getName());
        entity.setAppCode(appCode);
        entity.setModuleCode(moduleCode);
        entity.setHttpMethod(httpMethod);
        entity.setApiPath(pattern);
        entity.setResourcePath(pattern);
        entity.setStatus(STATUS_ENABLED);
        entity.setSortNo(0);
        entity.setDescription("后端接口：" + httpMethod + " " + pattern);
        if (newEntity) {
            permissionMapper.insert(entity);
        } else {
            permissionMapper.updateById(entity);
        }
    }

    /* ==================== 授权 ==================== */

    private void grantPermissions() {
        List<PermissionEntity> permissions = permissionMapper.selectList(Wrappers.<PermissionEntity>lambdaQuery()
                .eq(PermissionEntity::getStatus, STATUS_ENABLED));
        if (permissions.isEmpty()) {
            return;
        }

        RoleEntity superRole = roleMapper.selectOne(Wrappers.<RoleEntity>lambdaQuery()
                .eq(RoleEntity::getRoleCode, "PLATFORM_SUPER_ADMIN"));
        if (superRole != null) {
            permissions.forEach(permission -> grantIfAbsent(superRole.getId(), permission));
        }

        Map<String, List<PermissionEntity>> byApp = permissions.stream()
                .filter(permission -> StringUtils.hasText(permission.getAppCode()))
                .collect(Collectors.groupingBy(PermissionEntity::getAppCode));

        byApp.forEach((appCode, appPermissions) -> {
            RoleEntity adminRole = roleMapper.selectOne(Wrappers.<RoleEntity>lambdaQuery()
                    .eq(RoleEntity::getRoleCode, appCode + "_ADMIN"));
            if (adminRole != null) {
                appPermissions.forEach(permission -> grantIfAbsent(adminRole.getId(), permission));
            }
            RoleEntity operatorRole = roleMapper.selectOne(Wrappers.<RoleEntity>lambdaQuery()
                    .eq(RoleEntity::getRoleCode, appCode + "_OPERATOR"));
            if (operatorRole != null) {
                appPermissions.stream()
                        .filter(permission -> "PAGE".equals(permission.getPermissionType())
                                || "MENU".equals(permission.getPermissionType()))
                        .forEach(permission -> grantIfAbsent(operatorRole.getId(), permission));
            }
        });
    }

    private void grantIfAbsent(Long roleId, PermissionEntity permission) {
        Long count = rolePermissionMapper.selectCount(Wrappers.<RolePermissionEntity>lambdaQuery()
                .eq(RolePermissionEntity::getRoleId, roleId)
                .eq(RolePermissionEntity::getPermissionId, permission.getId()));
        if (count > 0) {
            return;
        }
        RolePermissionEntity link = new RolePermissionEntity();
        link.setRoleId(roleId);
        link.setPermissionId(permission.getId());
        link.setPermissionCode(permission.getPermissionCode());
        rolePermissionMapper.insert(link);
    }

    /* ==================== 清单模型 ==================== */

    @Data
    public static class MenuManifest {
        private List<Item> menus;

        @Data
        public static class Item {
            private String menuCode;
            private String menuName;
            private String menuType;
            private String appCode;
            private String parentCode;
            private String routeName;
            private String routePath;
            private String component;
            private String icon;
            private String permissionCode;
            private Integer sortNo;
        }
    }
}
