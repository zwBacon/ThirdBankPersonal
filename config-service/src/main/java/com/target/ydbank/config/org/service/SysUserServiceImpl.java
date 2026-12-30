package com.target.ydbank.config.org.service;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ydbank.config.org.convert.SysUserConvert;
import com.target.ydbank.config.org.dto.SysUserAddDTO;
import com.target.ydbank.config.org.dto.SysUserQueryDTO;
import com.target.ydbank.config.org.dto.SysUserUpdateDTO;
import com.target.ydbank.config.org.dto.SysUserVO;
import com.target.ydbank.config.org.entity.SysDept;
import com.target.ydbank.config.org.entity.SysOrg;
import com.target.ydbank.config.org.entity.SysPosition;
import com.target.ydbank.config.org.entity.SysRole;
import com.target.ydbank.config.org.entity.SysUser;
import com.target.ydbank.config.org.entity.SysUserRole;
import com.target.ydbank.config.org.enums.OrgStatus;
import com.target.ydbank.config.org.mapper.SysDeptMapper;
import com.target.ydbank.config.org.mapper.SysOrgMapper;
import com.target.ydbank.config.org.mapper.SysPositionMapper;
import com.target.ydbank.config.org.mapper.SysRoleMapper;
import com.target.ydbank.config.org.mapper.SysUserMapper;
import com.target.ydbank.config.org.mapper.SysUserRoleMapper;
import com.target.ydbank.config.support.UserContextHolder;
import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import com.target.ydbank.iam.core.IdempotentUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * 用户管理实现。
 * <p>
 * 关键约束：四要素齐全（机构、部门、岗位、岗位角色）；非超管仅可新增同机构同部门用户（R-005）；
 * 密码只能重置为初始口令并置首登标志（R-007）；停用前须完成在途审批任务交接（R-008）；
 * 状态流转使用条件更新（R-034）；写操作携带幂等键（R-035）。
 */
@Service
public class SysUserServiceImpl implements SysUserService {

    /** 新增用户幂等业务类型 */
    private static final String BIZ_TYPE_ADD = "CONFIG_USER_ADD";

    /** 修改用户幂等业务类型 */
    private static final String BIZ_TYPE_UPDATE = "CONFIG_USER_UPDATE";

    /** 用户状态流转幂等业务类型 */
    private static final String BIZ_TYPE_STATUS = "CONFIG_USER_STATUS";

    /** 重置密码幂等业务类型 */
    private static final String BIZ_TYPE_RESET_PASSWORD = "CONFIG_USER_RESET_PASSWORD";

    /** 新增场景的排他 ID 占位值，主键为正数，不会命中 */
    private static final Long NO_EXCLUDE_ID = 0L;

    /** 系统管理员角色编码：非超管新增用户的操作人须具备该角色 */
    private static final String SYSTEM_ADMIN_ROLE_CODE = "SYSTEM_ADMIN";

    /** 超级管理员用户标识 */
    private static final int SUPER_ADMIN_FLAG = 1;

    /** 首登须改密标志 */
    private static final int FIRST_LOGIN_FLAG = 1;

    private final SysUserMapper sysUserMapper;

    private final SysUserRoleMapper sysUserRoleMapper;

    private final SysOrgMapper sysOrgMapper;

    private final SysDeptMapper sysDeptMapper;

    private final SysPositionMapper sysPositionMapper;

    private final SysRoleMapper sysRoleMapper;

    private final SysUserConvert sysUserConvert;

    private final SysUserPermissionService sysUserPermissionService;

    private final StringRedisTemplate redisTemplate;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    private final String initialPassword;

    public SysUserServiceImpl(SysUserMapper sysUserMapper, SysUserRoleMapper sysUserRoleMapper,
                              SysOrgMapper sysOrgMapper, SysDeptMapper sysDeptMapper,
                              SysPositionMapper sysPositionMapper, SysRoleMapper sysRoleMapper,
                              SysUserConvert sysUserConvert,
                              SysUserPermissionService sysUserPermissionService,
                              StringRedisTemplate redisTemplate,
                              @Value("${ydbank.config.initial-password:Ydbank@123456}") String initialPassword) {
        this.sysUserMapper = sysUserMapper;
        this.sysUserRoleMapper = sysUserRoleMapper;
        this.sysOrgMapper = sysOrgMapper;
        this.sysDeptMapper = sysDeptMapper;
        this.sysPositionMapper = sysPositionMapper;
        this.sysRoleMapper = sysRoleMapper;
        this.sysUserConvert = sysUserConvert;
        this.sysUserPermissionService = sysUserPermissionService;
        this.redisTemplate = redisTemplate;
        this.initialPassword = initialPassword;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long add(SysUserAddDTO dto, String idempotentKey) {
        return withIdempotent(BIZ_TYPE_ADD, idempotentKey, () -> createUser(dto));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long userId, SysUserUpdateDTO dto, String idempotentKey) {
        withIdempotent(BIZ_TYPE_UPDATE, idempotentKey, () -> {
            modifyUser(userId, dto);
            return null;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void enable(Long userId, String idempotentKey) {
        withIdempotent(BIZ_TYPE_STATUS, idempotentKey, () -> {
            changeStatus(userId, OrgStatus.DISABLED, OrgStatus.ENABLED);
            return null;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void disable(Long userId, String idempotentKey) {
        withIdempotent(BIZ_TYPE_STATUS, idempotentKey, () -> {
            changeStatus(userId, OrgStatus.ENABLED, OrgStatus.DISABLED);
            return null;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void resetPassword(Long userId, String idempotentKey) {
        withIdempotent(BIZ_TYPE_RESET_PASSWORD, idempotentKey, () -> {
            doResetPassword(userId);
            return null;
        });
    }

    @Override
    public SysUserVO get(Long userId) {
        SysUser user = requireUser(userId);
        SysUserVO vo = sysUserConvert.toVO(user);
        fillNames(List.of(vo));
        List<Long> extraRoleIds = new ArrayList<>(new LinkedHashSet<>(
                sysUserRoleMapper.selectRoleIdsByUserId(userId)));
        vo.setExtraRoleIds(extraRoleIds);
        vo.setExtraRoleNames(resolveRoleNames(extraRoleIds));
        return vo;
    }

    @Override
    public Page<SysUserVO> page(SysUserQueryDTO query) {
        Page<SysUser> page = sysUserMapper.selectPage(
                new Page<>(query.getPageNum(), query.getPageSize()),
                Wrappers.<SysUser>lambdaQuery()
                        .eq(query.getOrgId() != null, SysUser::getOrgId, query.getOrgId())
                        .eq(query.getDeptId() != null, SysUser::getDeptId, query.getDeptId())
                        .eq(query.getPositionId() != null, SysUser::getPositionId, query.getPositionId())
                        .like(StringUtils.hasText(query.getUsername()), SysUser::getUsername, query.getUsername())
                        .like(StringUtils.hasText(query.getRealName()), SysUser::getRealName, query.getRealName())
                        .eq(StringUtils.hasText(query.getStatus()), SysUser::getStatus, query.getStatus())
                        .orderByAsc(SysUser::getId));
        List<SysUserVO> records = page.getRecords().stream().map(sysUserConvert::toVO).toList();
        fillNames(records);
        Page<SysUserVO> result = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        result.setRecords(records);
        return result;
    }

    @Override
    public long countPendingApprovalTasks(Long userId) {
        requireUser(userId);
        return sysUserMapper.countPendingApprovalTasks(userId);
    }

    /**
     * 新增用户：四要素齐全，岗位角色由岗位自动带出，初始口令 BCrypt 加密并置首登标志。
     */
    private Long createUser(SysUserAddDTO dto) {
        SysUser operator = requireOperator();
        boolean superAdminOperator = isSuperAdmin(operator);
        if (!superAdminOperator) {
            // R-005：非超管仅同机构同部门系统管理岗用户可新增，机构部门锁定为操作人所属
            if (!hasRoleCode(operator, SYSTEM_ADMIN_ROLE_CODE)) {
                throw new BizException(ErrorCode.GRANT_DENIED);
            }
            dto.setOrgId(operator.getOrgId());
            dto.setDeptId(operator.getDeptId());
        }
        if (sysUserMapper.countByUsername(dto.getUsername(), NO_EXCLUDE_ID) > 0) {
            throw new BizException(ErrorCode.USERNAME_DUPLICATED);
        }
        SysPosition position = requirePosition(dto.getPositionId());
        validateOrgDeptPosition(dto.getOrgId(), dto.getDeptId(), position);
        SysUser entity = sysUserConvert.toEntity(dto);
        entity.setId(IdWorker.getId());
        entity.setRoleId(position.getRoleId());
        entity.setPassword(passwordEncoder.encode(initialPassword));
        entity.setStatus(OrgStatus.ENABLED.name());
        entity.setFirstLoginFlag(FIRST_LOGIN_FLAG);
        entity.setSuperAdminFlag(0);
        entity.setApprovalEnabled(dto.getApprovalEnabled() == null ? 0 : dto.getApprovalEnabled());
        try {
            sysUserMapper.insert(entity);
        } catch (DuplicateKeyException ex) {
            throw new BizException(ErrorCode.USERNAME_DUPLICATED);
        }
        replaceExtraRoles(entity.getId(), dto.getExtraRoleIds());
        return entity.getId();
    }

    /**
     * 修改用户：岗位变更时岗位角色随之带出，附加角色整体替换。
     */
    private void modifyUser(Long userId, SysUserUpdateDTO dto) {
        SysUser existing = requireUser(userId);
        if (sysUserMapper.countByUsername(dto.getUsername(), userId) > 0) {
            throw new BizException(ErrorCode.USERNAME_DUPLICATED);
        }
        SysPosition position = requirePosition(dto.getPositionId());
        validateOrgDeptPosition(dto.getOrgId(), dto.getDeptId(), position);
        sysUserConvert.updateEntity(dto, existing);
        existing.setRoleId(position.getRoleId());
        try {
            if (sysUserMapper.updateById(existing) == 0) {
                throw new BizException(ErrorCode.OPTIMISTIC_LOCK_CONFLICT);
            }
        } catch (DuplicateKeyException ex) {
            throw new BizException(ErrorCode.USERNAME_DUPLICATED);
        }
        replaceExtraRoles(userId, dto.getExtraRoleIds());
    }

    /**
     * 状态流转：条件更新（R-034）；停用前校验在途审批任务交接（R-008）。
     * <p>
     * 停用即禁止登录：登录链路按用户状态拒绝签发令牌，已签发令牌由 iam-service 加入黑名单。
     */
    private void changeStatus(Long userId, OrgStatus expected, OrgStatus target) {
        SysUser existing = requireUser(userId);
        if (target.name().equals(existing.getStatus())) {
            return;
        }
        if (target == OrgStatus.DISABLED && sysUserMapper.countPendingApprovalTasks(userId) > 0) {
            throw new BizException(ErrorCode.USER_HANDOVER_PENDING);
        }
        if (sysUserMapper.casUpdateStatus(userId, expected.name(), target.name(), UserContextHolder.get()) == 0) {
            throw new BizException(ErrorCode.OPTIMISTIC_LOCK_CONFLICT);
        }
    }

    /**
     * 重置密码：只能重置为初始口令并置首登标志（R-007），密码哈希不外泄。
     */
    private void doResetPassword(Long userId) {
        requireUser(userId);
        if (sysUserMapper.updatePassword(userId, passwordEncoder.encode(initialPassword), FIRST_LOGIN_FLAG,
                UserContextHolder.get()) == 0) {
            throw new BizException(ErrorCode.USER_NOT_FOUND);
        }
    }

    /**
     * 替换附加角色：整体逻辑删除后重新写入，角色必须存在。
     */
    private void replaceExtraRoles(Long userId, List<Long> extraRoleIds) {
        List<Long> roleIds = distinctIds(extraRoleIds);
        sysUserRoleMapper.logicDeleteByUserId(userId, UserContextHolder.get());
        if (roleIds.isEmpty()) {
            return;
        }
        if (sysRoleMapper.selectBatchIds(roleIds).size() != roleIds.size()) {
            throw new BizException(ErrorCode.ROLE_NOT_FOUND);
        }
        for (Long roleId : roleIds) {
            SysUserRole entity = new SysUserRole();
            entity.setUserId(userId);
            entity.setRoleId(roleId);
            sysUserRoleMapper.insert(entity);
        }
    }

    /**
     * 校验四要素一致性：机构存在、部门属于该机构、岗位属于该部门且带出岗位角色。
     */
    private void validateOrgDeptPosition(Long orgId, Long deptId, SysPosition position) {
        SysOrg org = orgId == null ? null : sysOrgMapper.selectById(orgId);
        if (org == null) {
            throw new BizException(ErrorCode.ORG_NOT_FOUND);
        }
        SysDept dept = deptId == null ? null : sysDeptMapper.selectById(deptId);
        if (dept == null) {
            throw new BizException(ErrorCode.DEPT_NOT_FOUND);
        }
        if (!Objects.equals(dept.getOrgId(), org.getId())
                || !Objects.equals(position.getDeptId(), dept.getId())
                || !Objects.equals(position.getOrgId(), org.getId())) {
            throw new BizException(ErrorCode.USER_ORG_DEPT_POSITION_MISMATCH);
        }
        if (position.getRoleId() == null) {
            throw new BizException(ErrorCode.ROLE_NOT_FOUND);
        }
    }

    private SysPosition requirePosition(Long positionId) {
        SysPosition position = positionId == null ? null : sysPositionMapper.selectById(positionId);
        if (position == null) {
            throw new BizException(ErrorCode.POSITION_NOT_FOUND);
        }
        return position;
    }

    private SysUser requireUser(Long userId) {
        SysUser user = userId == null ? null : sysUserMapper.selectById(userId);
        if (user == null) {
            throw new BizException(ErrorCode.USER_NOT_FOUND);
        }
        return user;
    }

    /**
     * 当前操作人：身份只取网关签发的 X-User-Id。
     */
    private SysUser requireOperator() {
        SysUser operator = requireUserOrNull(UserContextHolder.get());
        if (operator == null) {
            throw new BizException(ErrorCode.GRANT_DENIED);
        }
        return operator;
    }

    private SysUser requireUserOrNull(Long userId) {
        return userId == null ? null : sysUserMapper.selectById(userId);
    }

    private boolean isSuperAdmin(SysUser user) {
        return user.getSuperAdminFlag() != null && user.getSuperAdminFlag() == SUPER_ADMIN_FLAG;
    }

    /**
     * 判断操作人是否具备指定角色编码（岗位角色与附加角色并集，仅启用中的角色生效）。
     */
    private boolean hasRoleCode(SysUser user, String roleCode) {
        Set<Long> roleIds = sysUserPermissionService.resolveActiveRoleIds(user.getId());
        if (roleIds.isEmpty()) {
            return false;
        }
        return sysRoleMapper.selectBatchIds(roleIds).stream()
                .anyMatch(role -> roleCode.equals(role.getRoleCode()));
    }

    /**
     * 回填机构、部门、岗位与岗位角色名称，批量查询避免逐行访问。
     */
    private void fillNames(List<SysUserVO> records) {
        if (records.isEmpty()) {
            return;
        }
        Map<Long, SysOrg> orgs = batchOrgs(records.stream().map(SysUserVO::getOrgId));
        Map<Long, SysDept> depts = batchDepts(records.stream().map(SysUserVO::getDeptId));
        Map<Long, SysPosition> positions = batchPositions(records.stream().map(SysUserVO::getPositionId));
        Map<Long, SysRole> roles = batchRoles(records.stream().map(SysUserVO::getRoleId));
        records.forEach(vo -> {
            SysOrg org = orgs.get(vo.getOrgId());
            if (org != null) {
                vo.setOrgName(org.getOrgName());
            }
            SysDept dept = depts.get(vo.getDeptId());
            if (dept != null) {
                vo.setDeptName(dept.getDeptName());
            }
            SysPosition position = positions.get(vo.getPositionId());
            if (position != null) {
                vo.setPositionName(position.getPositionName());
            }
            SysRole role = roles.get(vo.getRoleId());
            if (role != null) {
                vo.setRoleName(role.getRoleName());
            }
        });
    }

    private Map<Long, SysOrg> batchOrgs(java.util.stream.Stream<Long> ids) {
        Set<Long> keys = collectIds(ids);
        return keys.isEmpty() ? Map.of() : sysOrgMapper.selectBatchIds(keys).stream()
                .collect(Collectors.toMap(SysOrg::getId, Function.identity()));
    }

    private Map<Long, SysDept> batchDepts(java.util.stream.Stream<Long> ids) {
        Set<Long> keys = collectIds(ids);
        return keys.isEmpty() ? Map.of() : sysDeptMapper.selectBatchIds(keys).stream()
                .collect(Collectors.toMap(SysDept::getId, Function.identity()));
    }

    private Map<Long, SysPosition> batchPositions(java.util.stream.Stream<Long> ids) {
        Set<Long> keys = collectIds(ids);
        return keys.isEmpty() ? Map.of() : sysPositionMapper.selectBatchIds(keys).stream()
                .collect(Collectors.toMap(SysPosition::getId, Function.identity()));
    }

    private Map<Long, SysRole> batchRoles(java.util.stream.Stream<Long> ids) {
        Set<Long> keys = collectIds(ids);
        return keys.isEmpty() ? Map.of() : sysRoleMapper.selectBatchIds(keys).stream()
                .collect(Collectors.toMap(SysRole::getId, Function.identity()));
    }

    private Set<Long> collectIds(java.util.stream.Stream<Long> ids) {
        return ids.filter(Objects::nonNull).collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private List<String> resolveRoleNames(List<Long> roleIds) {
        if (roleIds.isEmpty()) {
            return List.of();
        }
        Map<Long, String> names = sysRoleMapper.selectBatchIds(roleIds).stream()
                .collect(Collectors.toMap(SysRole::getId, SysRole::getRoleName));
        return roleIds.stream().map(names::get).filter(Objects::nonNull).toList();
    }

    private List<Long> distinctIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        return new ArrayList<>(ids.stream().filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new)));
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
