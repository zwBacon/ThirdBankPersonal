package com.target.ydbank.config.org.service;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ydbank.config.org.convert.SysPositionConvert;
import com.target.ydbank.config.org.dto.SysPositionAddDTO;
import com.target.ydbank.config.org.dto.SysPositionQueryDTO;
import com.target.ydbank.config.org.dto.SysPositionUpdateDTO;
import com.target.ydbank.config.org.dto.SysPositionVO;
import com.target.ydbank.config.org.dto.SysRoleOptionVO;
import com.target.ydbank.config.org.entity.SysDept;
import com.target.ydbank.config.org.entity.SysOrg;
import com.target.ydbank.config.org.entity.SysPosition;
import com.target.ydbank.config.org.enums.OrgStatus;
import com.target.ydbank.config.org.mapper.SysDeptMapper;
import com.target.ydbank.config.org.mapper.SysOrgMapper;
import com.target.ydbank.config.org.mapper.SysPositionMapper;
import com.target.ydbank.config.org.mapper.SysRoleMapper;
import com.target.ydbank.config.support.UserContextHolder;
import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import com.target.ydbank.iam.core.IdempotentUtil;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * 岗位管理实现。
 * <p>
 * 关键约束：必须绑定岗位角色；同部门下岗位名称唯一（R-003）；被用户引用不可删除（R-004）；
 * 所属机构由部门带出；状态流转使用条件更新（R-034）；写操作携带幂等键（R-035）。
 */
@Service
public class SysPositionServiceImpl implements SysPositionService {

    /** 新增岗位幂等业务类型 */
    private static final String BIZ_TYPE_ADD = "CONFIG_POSITION_ADD";

    /** 修改岗位幂等业务类型 */
    private static final String BIZ_TYPE_UPDATE = "CONFIG_POSITION_UPDATE";

    /** 岗位状态流转幂等业务类型 */
    private static final String BIZ_TYPE_STATUS = "CONFIG_POSITION_STATUS";

    /** 删除岗位幂等业务类型 */
    private static final String BIZ_TYPE_DELETE = "CONFIG_POSITION_DELETE";

    /** 新增场景的排他 ID 占位值，主键为正数，不会命中 */
    private static final Long NO_EXCLUDE_ID = 0L;

    private final SysPositionMapper sysPositionMapper;

    private final SysDeptMapper sysDeptMapper;

    private final SysOrgMapper sysOrgMapper;

    private final SysRoleMapper sysRoleMapper;

    private final SysPositionConvert sysPositionConvert;

    private final StringRedisTemplate redisTemplate;

    public SysPositionServiceImpl(SysPositionMapper sysPositionMapper, SysDeptMapper sysDeptMapper,
                                  SysOrgMapper sysOrgMapper, SysRoleMapper sysRoleMapper,
                                  SysPositionConvert sysPositionConvert, StringRedisTemplate redisTemplate) {
        this.sysPositionMapper = sysPositionMapper;
        this.sysDeptMapper = sysDeptMapper;
        this.sysOrgMapper = sysOrgMapper;
        this.sysRoleMapper = sysRoleMapper;
        this.sysPositionConvert = sysPositionConvert;
        this.redisTemplate = redisTemplate;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long add(SysPositionAddDTO dto, String idempotentKey) {
        return withIdempotent(BIZ_TYPE_ADD, idempotentKey, () -> createPosition(dto));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long positionId, SysPositionUpdateDTO dto, String idempotentKey) {
        withIdempotent(BIZ_TYPE_UPDATE, idempotentKey, () -> {
            modifyPosition(positionId, dto);
            return null;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void enable(Long positionId, String idempotentKey) {
        withIdempotent(BIZ_TYPE_STATUS, idempotentKey, () -> {
            changeStatus(positionId, OrgStatus.DISABLED, OrgStatus.ENABLED);
            return null;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void disable(Long positionId, String idempotentKey) {
        withIdempotent(BIZ_TYPE_STATUS, idempotentKey, () -> {
            changeStatus(positionId, OrgStatus.ENABLED, OrgStatus.DISABLED);
            return null;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long positionId, String idempotentKey) {
        withIdempotent(BIZ_TYPE_DELETE, idempotentKey, () -> {
            removePosition(positionId);
            return null;
        });
    }

    @Override
    public SysPositionVO get(Long positionId) {
        SysPosition position = requirePosition(positionId);
        SysPositionVO vo = sysPositionConvert.toVO(position);
        fillNames(List.of(vo));
        return vo;
    }

    @Override
    public Page<SysPositionVO> page(SysPositionQueryDTO query) {
        Page<SysPosition> page = sysPositionMapper.selectPage(
                new Page<>(query.getPageNum(), query.getPageSize()),
                Wrappers.<SysPosition>lambdaQuery()
                        .eq(query.getOrgId() != null, SysPosition::getOrgId, query.getOrgId())
                        .eq(query.getDeptId() != null, SysPosition::getDeptId, query.getDeptId())
                        .like(StringUtils.hasText(query.getPositionCode()), SysPosition::getPositionCode,
                                query.getPositionCode())
                        .like(StringUtils.hasText(query.getPositionName()), SysPosition::getPositionName,
                                query.getPositionName())
                        .eq(StringUtils.hasText(query.getStatus()), SysPosition::getStatus, query.getStatus())
                        .orderByAsc(SysPosition::getSortNo)
                        .orderByAsc(SysPosition::getId));
        List<SysPositionVO> records = page.getRecords().stream().map(sysPositionConvert::toVO).toList();
        fillNames(records);
        Page<SysPositionVO> result = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        result.setRecords(records);
        return result;
    }

    /**
     * 新增岗位：角色必须存在，同部门下岗位名称唯一（R-003），所属机构由部门带出。
     */
    private Long createPosition(SysPositionAddDTO dto) {
        SysDept dept = requireDept(dto.getDeptId());
        requireRole(dto.getRoleId());
        if (sysPositionMapper.countByCode(dto.getPositionCode(), NO_EXCLUDE_ID) > 0) {
            throw new BizException(ErrorCode.POSITION_CODE_DUPLICATED);
        }
        if (sysPositionMapper.countByDeptAndName(dept.getId(), dto.getPositionName(), NO_EXCLUDE_ID) > 0) {
            throw new BizException(ErrorCode.POSITION_NAME_DUPLICATED);
        }
        SysPosition entity = sysPositionConvert.toEntity(dto);
        entity.setId(IdWorker.getId());
        entity.setDeptId(dept.getId());
        entity.setOrgId(dept.getOrgId());
        entity.setStatus(OrgStatus.ENABLED.name());
        entity.setSortNo(dto.getSortNo() == null ? 0 : dto.getSortNo());
        try {
            sysPositionMapper.insert(entity);
        } catch (DuplicateKeyException ex) {
            throw duplicateKeyAsBizException(ex);
        }
        return entity.getId();
    }

    /**
     * 修改岗位：角色必须存在，部门调整后所属机构随之带出。
     */
    private void modifyPosition(Long positionId, SysPositionUpdateDTO dto) {
        SysPosition existing = requirePosition(positionId);
        SysDept dept = requireDept(dto.getDeptId());
        requireRole(dto.getRoleId());
        if (sysPositionMapper.countByCode(dto.getPositionCode(), positionId) > 0) {
            throw new BizException(ErrorCode.POSITION_CODE_DUPLICATED);
        }
        if (sysPositionMapper.countByDeptAndName(dept.getId(), dto.getPositionName(), positionId) > 0) {
            throw new BizException(ErrorCode.POSITION_NAME_DUPLICATED);
        }
        sysPositionConvert.updateEntity(dto, existing);
        existing.setDeptId(dept.getId());
        existing.setOrgId(dept.getOrgId());
        try {
            if (sysPositionMapper.updateById(existing) == 0) {
                throw new BizException(ErrorCode.OPTIMISTIC_LOCK_CONFLICT);
            }
        } catch (DuplicateKeyException ex) {
            throw duplicateKeyAsBizException(ex);
        }
    }

    /**
     * 状态流转：条件更新，未命中旧状态即判定并发冲突（R-034）。
     */
    private void changeStatus(Long positionId, OrgStatus expected, OrgStatus target) {
        SysPosition existing = requirePosition(positionId);
        if (target.name().equals(existing.getStatus())) {
            return;
        }
        if (sysPositionMapper.casUpdateStatus(positionId, expected.name(), target.name(),
                UserContextHolder.get()) == 0) {
            throw new BizException(ErrorCode.OPTIMISTIC_LOCK_CONFLICT);
        }
    }

    /**
     * 删除岗位：被用户引用即拒绝，仅可停用（R-004）；删除为逻辑删除。
     */
    private void removePosition(Long positionId) {
        requirePosition(positionId);
        if (sysPositionMapper.countUsers(positionId) > 0) {
            throw new BizException(ErrorCode.POSITION_REFERENCED);
        }
        if (sysPositionMapper.logicDeleteById(positionId, UserContextHolder.get()) == 0) {
            throw new BizException(ErrorCode.POSITION_NOT_FOUND);
        }
    }

    private SysDept requireDept(Long deptId) {
        SysDept dept = deptId == null ? null : sysDeptMapper.selectById(deptId);
        if (dept == null) {
            throw new BizException(ErrorCode.DEPT_NOT_FOUND);
        }
        return dept;
    }

    private void requireRole(Long roleId) {
        if (roleId == null || sysRoleMapper.countById(roleId) == 0) {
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

    /**
     * 回填机构、部门与角色名称，批量查询避免逐行访问。
     */
    private void fillNames(List<SysPositionVO> records) {
        if (records.isEmpty()) {
            return;
        }
        Set<Long> orgIds = records.stream().map(SysPositionVO::getOrgId)
                .filter(Objects::nonNull).collect(Collectors.toCollection(LinkedHashSet::new));
        Set<Long> deptIds = records.stream().map(SysPositionVO::getDeptId)
                .filter(Objects::nonNull).collect(Collectors.toCollection(LinkedHashSet::new));
        Set<Long> roleIds = records.stream().map(SysPositionVO::getRoleId)
                .filter(Objects::nonNull).collect(Collectors.toCollection(LinkedHashSet::new));
        Map<Long, SysOrg> orgs = orgIds.isEmpty() ? Map.of()
                : sysOrgMapper.selectBatchIds(orgIds).stream()
                .collect(Collectors.toMap(SysOrg::getId, Function.identity()));
        Map<Long, SysDept> depts = deptIds.isEmpty() ? Map.of()
                : sysDeptMapper.selectBatchIds(deptIds).stream()
                .collect(Collectors.toMap(SysDept::getId, Function.identity()));
        Map<Long, SysRoleOptionVO> roles = roleIds.isEmpty() ? Map.of()
                : sysRoleMapper.selectRoleOptions(roleIds).stream()
                .collect(Collectors.toMap(SysRoleOptionVO::getId, Function.identity()));
        records.forEach(vo -> {
            SysOrg org = orgs.get(vo.getOrgId());
            if (org != null) {
                vo.setOrgName(org.getOrgName());
            }
            SysDept dept = depts.get(vo.getDeptId());
            if (dept != null) {
                vo.setDeptName(dept.getDeptName());
            }
            SysRoleOptionVO role = roles.get(vo.getRoleId());
            if (role != null) {
                vo.setRoleCode(role.getRoleCode());
                vo.setRoleName(role.getRoleName());
            }
        });
    }

    /**
     * 唯一索引冲突转业务异常：部门内岗位名称索引为 {@code uk_sys_position_dept_name}，其余为岗位编码。
     */
    private BizException duplicateKeyAsBizException(DuplicateKeyException ex) {
        String message = ex.getMessage() == null ? "" : ex.getMessage();
        return new BizException(message.contains("uk_sys_position_dept_name")
                ? ErrorCode.POSITION_NAME_DUPLICATED
                : ErrorCode.POSITION_CODE_DUPLICATED);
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
