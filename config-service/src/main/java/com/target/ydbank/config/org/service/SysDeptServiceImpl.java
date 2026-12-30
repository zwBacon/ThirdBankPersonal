package com.target.ydbank.config.org.service;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ydbank.config.org.convert.SysDeptConvert;
import com.target.ydbank.config.org.dto.SysDeptAddDTO;
import com.target.ydbank.config.org.dto.SysDeptQueryDTO;
import com.target.ydbank.config.org.dto.SysDeptUpdateDTO;
import com.target.ydbank.config.org.dto.SysDeptVO;
import com.target.ydbank.config.org.entity.SysDept;
import com.target.ydbank.config.org.entity.SysOrg;
import com.target.ydbank.config.org.enums.OrgStatus;
import com.target.ydbank.config.org.enums.OrgType;
import com.target.ydbank.config.org.mapper.SysDeptMapper;
import com.target.ydbank.config.org.mapper.SysOrgMapper;
import com.target.ydbank.config.org.mapper.SysPositionMapper;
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
 * 部门管理实现。
 * <p>
 * 关键约束：仅内部机构可建部门；同机构下部门名称唯一（R-002）；被岗位或用户引用不可删除（R-004）；
 * 状态流转使用条件更新（R-034）；写操作携带幂等键（R-035）。
 */
@Service
public class SysDeptServiceImpl implements SysDeptService {

    /** 新增部门幂等业务类型 */
    private static final String BIZ_TYPE_ADD = "CONFIG_DEPT_ADD";

    /** 修改部门幂等业务类型 */
    private static final String BIZ_TYPE_UPDATE = "CONFIG_DEPT_UPDATE";

    /** 部门状态流转幂等业务类型 */
    private static final String BIZ_TYPE_STATUS = "CONFIG_DEPT_STATUS";

    /** 删除部门幂等业务类型 */
    private static final String BIZ_TYPE_DELETE = "CONFIG_DEPT_DELETE";

    /** 新增场景的排他 ID 占位值，机构主键为正数，不会命中 */
    private static final Long NO_EXCLUDE_ID = 0L;

    private final SysDeptMapper sysDeptMapper;

    private final SysOrgMapper sysOrgMapper;

    private final SysPositionMapper sysPositionMapper;

    private final SysDeptConvert sysDeptConvert;

    private final StringRedisTemplate redisTemplate;

    public SysDeptServiceImpl(SysDeptMapper sysDeptMapper, SysOrgMapper sysOrgMapper,
                              SysPositionMapper sysPositionMapper, SysDeptConvert sysDeptConvert,
                              StringRedisTemplate redisTemplate) {
        this.sysDeptMapper = sysDeptMapper;
        this.sysOrgMapper = sysOrgMapper;
        this.sysPositionMapper = sysPositionMapper;
        this.sysDeptConvert = sysDeptConvert;
        this.redisTemplate = redisTemplate;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long add(SysDeptAddDTO dto, String idempotentKey) {
        return withIdempotent(BIZ_TYPE_ADD, idempotentKey, () -> createDept(dto));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long deptId, SysDeptUpdateDTO dto, String idempotentKey) {
        withIdempotent(BIZ_TYPE_UPDATE, idempotentKey, () -> {
            modifyDept(deptId, dto);
            return null;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void enable(Long deptId, String idempotentKey) {
        withIdempotent(BIZ_TYPE_STATUS, idempotentKey, () -> {
            changeStatus(deptId, OrgStatus.DISABLED, OrgStatus.ENABLED);
            return null;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void disable(Long deptId, String idempotentKey) {
        withIdempotent(BIZ_TYPE_STATUS, idempotentKey, () -> {
            changeStatus(deptId, OrgStatus.ENABLED, OrgStatus.DISABLED);
            return null;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long deptId, String idempotentKey) {
        withIdempotent(BIZ_TYPE_DELETE, idempotentKey, () -> {
            removeDept(deptId);
            return null;
        });
    }

    @Override
    public SysDeptVO get(Long deptId) {
        SysDept dept = requireDept(deptId);
        SysDeptVO vo = sysDeptConvert.toVO(dept);
        SysOrg org = sysOrgMapper.selectById(dept.getOrgId());
        if (org != null) {
            vo.setOrgName(org.getOrgName());
        }
        return vo;
    }

    @Override
    public Page<SysDeptVO> page(SysDeptQueryDTO query) {
        Page<SysDept> page = sysDeptMapper.selectPage(
                new Page<>(query.getPageNum(), query.getPageSize()),
                Wrappers.<SysDept>lambdaQuery()
                        .eq(query.getOrgId() != null, SysDept::getOrgId, query.getOrgId())
                        .like(StringUtils.hasText(query.getDeptCode()), SysDept::getDeptCode, query.getDeptCode())
                        .like(StringUtils.hasText(query.getDeptName()), SysDept::getDeptName, query.getDeptName())
                        .eq(StringUtils.hasText(query.getStatus()), SysDept::getStatus, query.getStatus())
                        .orderByAsc(SysDept::getSortNo)
                        .orderByAsc(SysDept::getId));
        List<SysDeptVO> records = page.getRecords().stream().map(sysDeptConvert::toVO).toList();
        fillOrgNames(records);
        Page<SysDeptVO> result = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        result.setRecords(records);
        return result;
    }

    /**
     * 新增部门：仅内部机构可建部门，同机构下部门名称唯一（R-002）。
     */
    private Long createDept(SysDeptAddDTO dto) {
        SysOrg org = loadInternalOrg(dto.getOrgId());
        if (sysDeptMapper.countByCode(dto.getDeptCode(), NO_EXCLUDE_ID) > 0) {
            throw new BizException(ErrorCode.DEPT_CODE_DUPLICATED);
        }
        if (sysDeptMapper.countByOrgAndName(org.getId(), dto.getDeptName(), NO_EXCLUDE_ID) > 0) {
            throw new BizException(ErrorCode.DEPT_NAME_DUPLICATED);
        }
        SysDept entity = sysDeptConvert.toEntity(dto);
        entity.setId(IdWorker.getId());
        entity.setOrgId(org.getId());
        entity.setStatus(OrgStatus.ENABLED.name());
        entity.setSortNo(dto.getSortNo() == null ? 0 : dto.getSortNo());
        try {
            sysDeptMapper.insert(entity);
        } catch (DuplicateKeyException ex) {
            throw duplicateKeyAsBizException(ex);
        }
        return entity.getId();
    }

    /**
     * 修改部门：机构调整时同步刷新其下岗位的所属机构，保持机构—部门—岗位一致。
     */
    private void modifyDept(Long deptId, SysDeptUpdateDTO dto) {
        SysDept existing = requireDept(deptId);
        SysOrg org = loadInternalOrg(dto.getOrgId());
        if (sysDeptMapper.countByCode(dto.getDeptCode(), deptId) > 0) {
            throw new BizException(ErrorCode.DEPT_CODE_DUPLICATED);
        }
        if (sysDeptMapper.countByOrgAndName(org.getId(), dto.getDeptName(), deptId) > 0) {
            throw new BizException(ErrorCode.DEPT_NAME_DUPLICATED);
        }
        boolean orgChanged = !Objects.equals(existing.getOrgId(), org.getId());
        sysDeptConvert.updateEntity(dto, existing);
        existing.setOrgId(org.getId());
        try {
            if (sysDeptMapper.updateById(existing) == 0) {
                throw new BizException(ErrorCode.OPTIMISTIC_LOCK_CONFLICT);
            }
        } catch (DuplicateKeyException ex) {
            throw duplicateKeyAsBizException(ex);
        }
        if (orgChanged) {
            sysPositionMapper.updateOrgIdByDeptId(deptId, org.getId(), UserContextHolder.get());
        }
    }

    /**
     * 状态流转：条件更新，未命中旧状态即判定并发冲突（R-034）。
     */
    private void changeStatus(Long deptId, OrgStatus expected, OrgStatus target) {
        SysDept existing = requireDept(deptId);
        if (target.name().equals(existing.getStatus())) {
            return;
        }
        if (sysDeptMapper.casUpdateStatus(deptId, expected.name(), target.name(), UserContextHolder.get()) == 0) {
            throw new BizException(ErrorCode.OPTIMISTIC_LOCK_CONFLICT);
        }
    }

    /**
     * 删除部门：被岗位或用户引用即拒绝，仅可停用（R-004）；删除为逻辑删除。
     */
    private void removeDept(Long deptId) {
        requireDept(deptId);
        if (sysDeptMapper.countPositions(deptId) > 0 || sysDeptMapper.countUsers(deptId) > 0) {
            throw new BizException(ErrorCode.DEPT_REFERENCED);
        }
        if (sysDeptMapper.logicDeleteById(deptId, UserContextHolder.get()) == 0) {
            throw new BizException(ErrorCode.DEPT_NOT_FOUND);
        }
    }

    private SysOrg loadInternalOrg(Long orgId) {
        SysOrg org = orgId == null ? null : sysOrgMapper.selectById(orgId);
        if (org == null) {
            throw new BizException(ErrorCode.ORG_NOT_FOUND);
        }
        if (!OrgType.INTERNAL.name().equals(org.getOrgType())) {
            throw new BizException(ErrorCode.DEPT_ORG_NOT_INTERNAL);
        }
        return org;
    }

    private SysDept requireDept(Long deptId) {
        SysDept dept = deptId == null ? null : sysDeptMapper.selectById(deptId);
        if (dept == null) {
            throw new BizException(ErrorCode.DEPT_NOT_FOUND);
        }
        return dept;
    }

    private void fillOrgNames(List<SysDeptVO> records) {
        Set<Long> orgIds = records.stream().map(SysDeptVO::getOrgId)
                .filter(Objects::nonNull).collect(Collectors.toCollection(LinkedHashSet::new));
        if (orgIds.isEmpty()) {
            return;
        }
        Map<Long, SysOrg> orgs = sysOrgMapper.selectBatchIds(orgIds).stream()
                .collect(Collectors.toMap(SysOrg::getId, Function.identity()));
        records.forEach(vo -> {
            SysOrg org = orgs.get(vo.getOrgId());
            if (org != null) {
                vo.setOrgName(org.getOrgName());
            }
        });
    }

    /**
     * 唯一索引冲突转业务异常：机构内部门名称索引为 {@code uk_sys_dept_org_name}，其余为部门编码。
     */
    private BizException duplicateKeyAsBizException(DuplicateKeyException ex) {
        String message = ex.getMessage() == null ? "" : ex.getMessage();
        return new BizException(message.contains("uk_sys_dept_org_name")
                ? ErrorCode.DEPT_NAME_DUPLICATED
                : ErrorCode.DEPT_CODE_DUPLICATED);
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
