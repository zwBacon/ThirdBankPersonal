package com.target.ydbank.config.org.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ydbank.config.org.convert.SysPermissionConvert;
import com.target.ydbank.config.org.dto.SysPermissionQueryDTO;
import com.target.ydbank.config.org.dto.SysPermissionRoleVO;
import com.target.ydbank.config.org.dto.SysPermissionUpdateDTO;
import com.target.ydbank.config.org.dto.SysPermissionVO;
import com.target.ydbank.config.org.entity.SysMenu;
import com.target.ydbank.config.org.entity.SysPermission;
import com.target.ydbank.config.org.enums.OrgStatus;
import com.target.ydbank.config.org.mapper.SysMenuMapper;
import com.target.ydbank.config.org.mapper.SysPermissionMapper;
import com.target.ydbank.config.org.support.PermissionCachePublisher;
import com.target.ydbank.config.support.UserContextHolder;
import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import com.target.ydbank.iam.core.IdempotentUtil;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * 权限管理实现。
 * <p>
 * 关键约束：权限资源只能由启动扫描注册，权限码不可修改（R-012）；
 * 停用后网关拦截返回 423，故状态变更须递增权限版本号并发布频道通知（R-013、R-039）。
 */
@Service
public class SysPermissionServiceImpl implements SysPermissionService {

    /** 编辑权限幂等业务类型 */
    private static final String BIZ_TYPE_UPDATE = "CONFIG_PERMISSION_UPDATE";

    /** 权限状态流转幂等业务类型 */
    private static final String BIZ_TYPE_STATUS = "CONFIG_PERMISSION_STATUS";

    private final SysPermissionMapper sysPermissionMapper;

    private final SysMenuMapper sysMenuMapper;

    private final SysPermissionConvert sysPermissionConvert;

    private final PermissionCachePublisher permissionCachePublisher;

    private final StringRedisTemplate redisTemplate;

    public SysPermissionServiceImpl(SysPermissionMapper sysPermissionMapper, SysMenuMapper sysMenuMapper,
                                    SysPermissionConvert sysPermissionConvert,
                                    PermissionCachePublisher permissionCachePublisher,
                                    StringRedisTemplate redisTemplate) {
        this.sysPermissionMapper = sysPermissionMapper;
        this.sysMenuMapper = sysMenuMapper;
        this.sysPermissionConvert = sysPermissionConvert;
        this.permissionCachePublisher = permissionCachePublisher;
        this.redisTemplate = redisTemplate;
    }

    @Override
    public Page<SysPermissionVO> page(SysPermissionQueryDTO query) {
        Page<SysPermission> page = sysPermissionMapper.selectPage(
                new Page<>(query.getPageNum(), query.getPageSize()),
                Wrappers.<SysPermission>lambdaQuery()
                        .eq(StringUtils.hasText(query.getModuleCode()), SysPermission::getModuleCode,
                                query.getModuleCode())
                        .like(StringUtils.hasText(query.getPermCode()), SysPermission::getPermCode,
                                query.getPermCode())
                        .like(StringUtils.hasText(query.getPermName()), SysPermission::getPermName,
                                query.getPermName())
                        .eq(StringUtils.hasText(query.getPermType()), SysPermission::getPermType,
                                query.getPermType())
                        .eq(StringUtils.hasText(query.getGroupName()), SysPermission::getGroupName,
                                query.getGroupName())
                        .eq(StringUtils.hasText(query.getStatus()), SysPermission::getStatus, query.getStatus())
                        .orderByAsc(SysPermission::getModuleCode)
                        .orderByAsc(SysPermission::getPermCode));
        List<SysPermissionVO> records = page.getRecords().stream().map(sysPermissionConvert::toVO).toList();
        fillMenuNames(records);
        Page<SysPermissionVO> result = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        result.setRecords(records);
        return result;
    }

    /**
     * 编辑名称与分组：权限码与权限类型不接受修改（R-012）。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long permissionId, SysPermissionUpdateDTO dto, String idempotentKey) {
        withIdempotent(BIZ_TYPE_UPDATE, idempotentKey, () -> {
            SysPermission existing = requirePermission(permissionId);
            existing.setPermName(dto.getPermName());
            existing.setGroupName(dto.getGroupName());
            existing.setRemark(dto.getRemark());
            if (sysPermissionMapper.updateById(existing) == 0) {
                throw new BizException(ErrorCode.OPTIMISTIC_LOCK_CONFLICT);
            }
            return null;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void enable(Long permissionId, String idempotentKey) {
        withIdempotent(BIZ_TYPE_STATUS, idempotentKey, () -> {
            changeStatus(permissionId, OrgStatus.DISABLED, OrgStatus.ENABLED);
            return null;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void disable(Long permissionId, String idempotentKey) {
        withIdempotent(BIZ_TYPE_STATUS, idempotentKey, () -> {
            changeStatus(permissionId, OrgStatus.ENABLED, OrgStatus.DISABLED);
            return null;
        });
    }

    @Override
    public List<SysPermissionRoleVO> references(Long permissionId) {
        requirePermission(permissionId);
        return sysPermissionMapper.selectReferencedRoles(permissionId);
    }

    /**
     * 状态流转：条件更新后递增权限版本号并发布通知，网关按版本号重载快照（R-013、R-039）。
     */
    private void changeStatus(Long permissionId, OrgStatus expected, OrgStatus target) {
        SysPermission existing = requirePermission(permissionId);
        if (target.name().equals(existing.getStatus())) {
            return;
        }
        if (sysPermissionMapper.casUpdateStatus(permissionId, expected.name(), target.name(),
                UserContextHolder.get()) == 0) {
            throw new BizException(ErrorCode.OPTIMISTIC_LOCK_CONFLICT);
        }
        permissionCachePublisher.bumpVersion();
    }

    private SysPermission requirePermission(Long permissionId) {
        SysPermission permission = permissionId == null ? null : sysPermissionMapper.selectById(permissionId);
        if (permission == null) {
            throw new BizException(ErrorCode.PERMISSION_NOT_FOUND);
        }
        return permission;
    }

    /**
     * 回填所属页面菜单名称，批量查询避免逐行访问。
     */
    private void fillMenuNames(List<SysPermissionVO> records) {
        if (records.isEmpty()) {
            return;
        }
        Set<Long> menuIds = records.stream().map(SysPermissionVO::getMenuId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        if (menuIds.isEmpty()) {
            return;
        }
        Map<Long, String> menuNames = sysMenuMapper.selectBatchIds(menuIds).stream()
                .collect(Collectors.toMap(SysMenu::getId, SysMenu::getMenuName, (left, right) -> left));
        records.forEach(vo -> vo.setMenuName(menuNames.get(vo.getMenuId())));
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
