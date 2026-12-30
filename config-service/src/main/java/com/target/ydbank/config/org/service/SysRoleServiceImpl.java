package com.target.ydbank.config.org.service;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ydbank.config.org.convert.SysRoleConvert;
import com.target.ydbank.config.org.dto.SysPermissionGroupVO;
import com.target.ydbank.config.org.dto.SysPermissionOptionVO;
import com.target.ydbank.config.org.dto.SysRoleAddDTO;
import com.target.ydbank.config.org.dto.SysRoleDetailVO;
import com.target.ydbank.config.org.dto.SysRoleGrantDTO;
import com.target.ydbank.config.org.dto.SysRoleQueryDTO;
import com.target.ydbank.config.org.dto.SysRoleUpdateDTO;
import com.target.ydbank.config.org.dto.SysRoleVO;
import com.target.ydbank.config.org.entity.SysRole;
import com.target.ydbank.config.org.entity.SysRoleMenu;
import com.target.ydbank.config.org.entity.SysRoleModule;
import com.target.ydbank.config.org.entity.SysRolePermission;
import com.target.ydbank.config.org.enums.OrgStatus;
import com.target.ydbank.config.org.mapper.SysPermissionMapper;
import com.target.ydbank.config.org.mapper.SysRoleMapper;
import com.target.ydbank.config.org.mapper.SysRoleMenuMapper;
import com.target.ydbank.config.org.mapper.SysRoleModuleMapper;
import com.target.ydbank.config.org.mapper.SysRolePermissionMapper;
import com.target.ydbank.config.org.support.PermissionCachePublisher;
import com.target.ydbank.config.support.UserContextHolder;
import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import com.target.ydbank.iam.core.IdempotentUtil;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;

/**
 * 角色管理实现。
 * <p>
 * 关键约束：超级管理员角色不可编辑、不可停用、不可删除；授权以权限码为原子单位并跨页面去重（R-010）；
 * 授权变更（含启停、删除）递增权限版本号并发布失效通知（R-039）；状态流转使用条件更新（R-034）。
 */
@Service
public class SysRoleServiceImpl implements SysRoleService {

    /** 新增角色幂等业务类型 */
    private static final String BIZ_TYPE_ADD = "CONFIG_ROLE_ADD";

    /** 修改角色幂等业务类型 */
    private static final String BIZ_TYPE_UPDATE = "CONFIG_ROLE_UPDATE";

    /** 角色状态流转幂等业务类型 */
    private static final String BIZ_TYPE_STATUS = "CONFIG_ROLE_STATUS";

    /** 删除角色幂等业务类型 */
    private static final String BIZ_TYPE_DELETE = "CONFIG_ROLE_DELETE";

    /** 角色授权幂等业务类型 */
    private static final String BIZ_TYPE_GRANT = "CONFIG_ROLE_GRANT";

    /** 新增场景的排他 ID 占位值，主键为正数，不会命中 */
    private static final Long NO_EXCLUDE_ID = 0L;

    /** 超级管理员角色标识 */
    private static final int SUPER_ADMIN_FLAG = 1;

    /** 业务角色类型 */
    private static final String ROLE_TYPE_BUSINESS = "BUSINESS";

    private final SysRoleMapper sysRoleMapper;

    private final SysRoleMenuMapper sysRoleMenuMapper;

    private final SysRolePermissionMapper sysRolePermissionMapper;

    private final SysRoleModuleMapper sysRoleModuleMapper;

    private final SysPermissionMapper sysPermissionMapper;

    private final SysRoleConvert sysRoleConvert;

    private final PermissionCachePublisher permissionCachePublisher;

    private final StringRedisTemplate redisTemplate;

    public SysRoleServiceImpl(SysRoleMapper sysRoleMapper, SysRoleMenuMapper sysRoleMenuMapper,
                              SysRolePermissionMapper sysRolePermissionMapper,
                              SysRoleModuleMapper sysRoleModuleMapper, SysPermissionMapper sysPermissionMapper,
                              SysRoleConvert sysRoleConvert, PermissionCachePublisher permissionCachePublisher,
                              StringRedisTemplate redisTemplate) {
        this.sysRoleMapper = sysRoleMapper;
        this.sysRoleMenuMapper = sysRoleMenuMapper;
        this.sysRolePermissionMapper = sysRolePermissionMapper;
        this.sysRoleModuleMapper = sysRoleModuleMapper;
        this.sysPermissionMapper = sysPermissionMapper;
        this.sysRoleConvert = sysRoleConvert;
        this.permissionCachePublisher = permissionCachePublisher;
        this.redisTemplate = redisTemplate;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long add(SysRoleAddDTO dto, String idempotentKey) {
        return withIdempotent(BIZ_TYPE_ADD, idempotentKey, () -> createRole(dto));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long roleId, SysRoleUpdateDTO dto, String idempotentKey) {
        withIdempotent(BIZ_TYPE_UPDATE, idempotentKey, () -> {
            modifyRole(roleId, dto);
            return null;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void enable(Long roleId, String idempotentKey) {
        withIdempotent(BIZ_TYPE_STATUS, idempotentKey, () -> {
            changeStatus(roleId, OrgStatus.DISABLED, OrgStatus.ENABLED);
            return null;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void disable(Long roleId, String idempotentKey) {
        withIdempotent(BIZ_TYPE_STATUS, idempotentKey, () -> {
            changeStatus(roleId, OrgStatus.ENABLED, OrgStatus.DISABLED);
            return null;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long roleId, String idempotentKey) {
        withIdempotent(BIZ_TYPE_DELETE, idempotentKey, () -> {
            removeRole(roleId);
            return null;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void grant(Long roleId, SysRoleGrantDTO dto, String idempotentKey) {
        withIdempotent(BIZ_TYPE_GRANT, idempotentKey, () -> {
            applyGrant(roleId, dto);
            return null;
        });
    }

    @Override
    public SysRoleDetailVO getDetail(Long roleId) {
        SysRole role = requireRole(roleId);
        SysRoleDetailVO vo = sysRoleConvert.toDetailVO(role);
        vo.setMenuIds(new ArrayList<>(new LinkedHashSet<>(sysRoleMenuMapper.selectMenuIdsByRoleId(roleId))));
        vo.setPermissionCodes(new ArrayList<>(new LinkedHashSet<>(
                sysRoleMapper.selectPermissionCodesByRoleId(roleId))));
        vo.setModuleCodes(new ArrayList<>(new LinkedHashSet<>(
                sysRoleModuleMapper.selectModuleCodesByRoleId(roleId))));
        return vo;
    }

    @Override
    public Page<SysRoleVO> page(SysRoleQueryDTO query) {        Page<SysRole> page = sysRoleMapper.selectPage(
                new Page<>(query.getPageNum(), query.getPageSize()),
                Wrappers.<SysRole>lambdaQuery()
                        .like(StringUtils.hasText(query.getRoleCode()), SysRole::getRoleCode, query.getRoleCode())
                        .like(StringUtils.hasText(query.getRoleName()), SysRole::getRoleName, query.getRoleName())
                        .eq(StringUtils.hasText(query.getStatus()), SysRole::getStatus, query.getStatus())
                        .orderByAsc(SysRole::getId));
        Page<SysRoleVO> result = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        result.setRecords(page.getRecords().stream().map(sysRoleConvert::toVO).toList());
        return result;
    }

    @Override
    public List<SysPermissionGroupVO> listPermissionOptions(String moduleCode) {
        List<SysPermissionOptionVO> options = sysPermissionMapper.selectPermissionOptions(moduleCode);
        Map<Long, SysPermissionGroupVO> groups = new LinkedHashMap<>();
        for (SysPermissionOptionVO option : options) {
            SysPermissionGroupVO group = groups.computeIfAbsent(option.getMenuId(), menuId -> {
                SysPermissionGroupVO created = new SysPermissionGroupVO();
                created.setMenuId(menuId);
                created.setMenuName(option.getMenuName() == null ? "未分组" : option.getMenuName());
                created.setPermissions(new ArrayList<>());
                return created;
            });
            group.getPermissions().add(option);
        }
        return new ArrayList<>(groups.values());
    }

    /**
     * 新增角色：角色编码全局唯一，新增为业务角色且非超级管理员角色。
     */
    private Long createRole(SysRoleAddDTO dto) {
        if (sysRoleMapper.countByCode(dto.getRoleCode(), NO_EXCLUDE_ID) > 0) {
            throw new BizException(ErrorCode.ROLE_CODE_DUPLICATED);
        }
        SysRole entity = sysRoleConvert.toEntity(dto);
        entity.setId(IdWorker.getId());
        entity.setRoleType(ROLE_TYPE_BUSINESS);
        entity.setSuperAdminFlag(0);
        entity.setStatus(OrgStatus.ENABLED.name());
        try {
            sysRoleMapper.insert(entity);
        } catch (DuplicateKeyException ex) {
            throw new BizException(ErrorCode.ROLE_CODE_DUPLICATED);
        }
        return entity.getId();
    }

    /**
     * 修改角色：角色编码不可修改，超级管理员角色不可编辑。
     */
    private void modifyRole(Long roleId, SysRoleUpdateDTO dto) {
        SysRole existing = requireRole(roleId);
        assertEditable(existing);
        sysRoleConvert.updateEntity(dto, existing);
        if (sysRoleMapper.updateById(existing) == 0) {
            throw new BizException(ErrorCode.OPTIMISTIC_LOCK_CONFLICT);
        }
    }

    /**
     * 状态流转：条件更新（R-034），并刷新权限缓存（R-039）。
     * <p>
     * 停用即移除角色授权缓存，关联用户立即失去该角色权限；启用则重新装载其权限码。
     */
    private void changeStatus(Long roleId, OrgStatus expected, OrgStatus target) {
        SysRole existing = requireRole(roleId);
        assertEditable(existing);
        if (target.name().equals(existing.getStatus())) {
            return;
        }
        if (sysRoleMapper.casUpdateStatus(roleId, expected.name(), target.name(), UserContextHolder.get()) == 0) {
            throw new BizException(ErrorCode.OPTIMISTIC_LOCK_CONFLICT);
        }
        if (target == OrgStatus.DISABLED) {
            permissionCachePublisher.evictRole(existing.getRoleCode());
        } else {
            permissionCachePublisher.publishRolePermissions(existing.getRoleCode(),
                    sysRoleMapper.selectPermissionCodesByRoleId(roleId));
        }
    }

    /**
     * 删除角色：被岗位或用户引用即拒绝（R-004）；超级管理员角色不可删除；逻辑删除并移除缓存。
     */
    private void removeRole(Long roleId) {
        SysRole existing = requireRole(roleId);
        assertEditable(existing);
        if (sysRoleMapper.countPositions(roleId) > 0 || sysRoleMapper.countUsers(roleId) > 0
                || sysRoleMapper.countUserRoleRefs(roleId) > 0) {
            throw new BizException(ErrorCode.ROLE_REFERENCED);
        }
        if (sysRoleMapper.logicDeleteById(roleId, UserContextHolder.get()) == 0) {
            throw new BizException(ErrorCode.ROLE_NOT_FOUND);
        }
        permissionCachePublisher.evictRole(existing.getRoleCode());
    }

    /**
     * 授权：三部分整体替换。
     * <p>
     * 页面可见按菜单勾选，接口权限以权限码为原子单位并去重（R-010），模块范围按 module_code 勾选；
     * 授权完成后刷新角色授权缓存并递增权限版本号（R-039）。
     */
    private void applyGrant(Long roleId, SysRoleGrantDTO dto) {
        SysRole existing = requireRole(roleId);
        assertEditable(existing);
        List<Long> menuIds = distinctIds(dto.getMenuIds());
        Set<String> permissionCodes = distinctCodes(dto.getPermissionCodes());
        Set<String> moduleCodes = distinctCodes(dto.getModuleCodes());

        if (!menuIds.isEmpty() && sysRoleMapper.countMenusByIds(menuIds) != menuIds.size()) {
            throw new BizException(ErrorCode.MENU_NOT_FOUND);
        }
        if (!permissionCodes.isEmpty()
                && sysRoleMapper.countPermissionsByCodes(permissionCodes) != permissionCodes.size()) {
            throw new BizException(ErrorCode.PERMISSION_NOT_FOUND);
        }
        if (!moduleCodes.isEmpty() && sysRoleMapper.countModulesByCodes(moduleCodes) != moduleCodes.size()) {
            throw new BizException(ErrorCode.MODULE_NOT_FOUND);
        }
        List<Long> permissionIds = permissionCodes.isEmpty()
                ? List.of() : sysRoleMapper.selectPermissionIdsByCodes(permissionCodes);

        Long operatorId = UserContextHolder.get();
        sysRoleMenuMapper.logicDeleteByRoleId(roleId, operatorId);
        sysRolePermissionMapper.logicDeleteByRoleId(roleId, operatorId);
        sysRoleModuleMapper.logicDeleteByRoleId(roleId, operatorId);
        for (Long menuId : menuIds) {
            SysRoleMenu entity = new SysRoleMenu();
            entity.setRoleId(roleId);
            entity.setMenuId(menuId);
            sysRoleMenuMapper.insert(entity);
        }
        for (Long permissionId : new LinkedHashSet<>(permissionIds)) {
            SysRolePermission entity = new SysRolePermission();
            entity.setRoleId(roleId);
            entity.setPermissionId(permissionId);
            sysRolePermissionMapper.insert(entity);
        }
        for (String moduleCode : moduleCodes) {
            SysRoleModule entity = new SysRoleModule();
            entity.setRoleId(roleId);
            entity.setModuleCode(moduleCode);
            sysRoleModuleMapper.insert(entity);
        }

        if (OrgStatus.ENABLED.name().equals(existing.getStatus())) {
            permissionCachePublisher.publishRolePermissions(existing.getRoleCode(),
                    sysRoleMapper.selectPermissionCodesByRoleId(roleId));
        } else {
            permissionCachePublisher.evictRole(existing.getRoleCode());
        }
    }

    private SysRole requireRole(Long roleId) {
        SysRole role = roleId == null ? null : sysRoleMapper.selectById(roleId);
        if (role == null) {
            throw new BizException(ErrorCode.ROLE_NOT_FOUND);
        }
        return role;
    }

    /**
     * 超级管理员角色不可编辑、不可停用、不可删除（按 super_admin_flag 判定，禁止以角色编码判定）。
     */
    private void assertEditable(SysRole role) {
        if (role.getSuperAdminFlag() != null && role.getSuperAdminFlag() == SUPER_ADMIN_FLAG) {
            throw new BizException(ErrorCode.ROLE_SUPER_ADMIN_PROTECTED);
        }
    }

    private List<Long> distinctIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        return new ArrayList<>(ids.stream().filter(Objects::nonNull)
                .collect(java.util.stream.Collectors.toCollection(LinkedHashSet::new)));
    }

    private Set<String> distinctCodes(List<String> codes) {
        Set<String> result = new LinkedHashSet<>();
        if (codes == null) {
            return result;
        }
        codes.stream().filter(StringUtils::hasText).map(String::trim).forEach(result::add);
        return result;
    }

    /**
     * 幂等执行：先抢占幂等键，业务失败则释放键位以便重试（R-035）。
     */
    private <T> T withIdempotent(String bizType, String idempotentKey, Supplier<T> action) {
        IdempotentUtil.check(redisTemplate, bizType, idempotentKey);
        try {
            return action.get();
        } catch (RuntimeException ex) {
            IdempotentUtil.release(redisTemplate, bizType, idempotentKey);
            throw ex;
        }
    }
}
