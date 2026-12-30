package com.target.ydbank.config.org.service;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ydbank.config.org.convert.SysOrgConvert;
import com.target.ydbank.config.org.dto.SysOrgAddDTO;
import com.target.ydbank.config.org.dto.SysOrgQueryDTO;
import com.target.ydbank.config.org.dto.SysOrgReferenceItemVO;
import com.target.ydbank.config.org.dto.SysOrgReferenceVO;
import com.target.ydbank.config.org.dto.SysOrgUpdateDTO;
import com.target.ydbank.config.org.dto.SysOrgVO;
import com.target.ydbank.config.org.entity.SysOrg;
import com.target.ydbank.config.org.enums.OrgStatus;
import com.target.ydbank.config.org.enums.OrgType;
import com.target.ydbank.config.org.mapper.OrgReferenceMapper;
import com.target.ydbank.config.org.mapper.SysOrgMapper;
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
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * 机构管理实现。
 * <p>
 * 关键约束：机构代码全局唯一且创建后不可修改（R-001）；被引用不可删除、停用须先停用下级（R-004）；
 * 状态流转使用条件更新（R-034）；写操作携带幂等键（R-035）。
 */
@Service
public class SysOrgServiceImpl implements SysOrgService {

    /** 新增机构幂等业务类型 */
    private static final String BIZ_TYPE_ADD = "CONFIG_ORG_ADD";

    /** 修改机构幂等业务类型 */
    private static final String BIZ_TYPE_UPDATE = "CONFIG_ORG_UPDATE";

    /** 机构状态流转幂等业务类型 */
    private static final String BIZ_TYPE_STATUS = "CONFIG_ORG_STATUS";

    /** 删除机构幂等业务类型 */
    private static final String BIZ_TYPE_DELETE = "CONFIG_ORG_DELETE";

    private final SysOrgMapper sysOrgMapper;

    private final OrgReferenceMapper orgReferenceMapper;

    private final SysOrgConvert sysOrgConvert;

    private final StringRedisTemplate redisTemplate;

    public SysOrgServiceImpl(SysOrgMapper sysOrgMapper, OrgReferenceMapper orgReferenceMapper,
                             SysOrgConvert sysOrgConvert, StringRedisTemplate redisTemplate) {
        this.sysOrgMapper = sysOrgMapper;
        this.orgReferenceMapper = orgReferenceMapper;
        this.sysOrgConvert = sysOrgConvert;
        this.redisTemplate = redisTemplate;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long add(SysOrgAddDTO dto, String idempotentKey) {
        return withIdempotent(BIZ_TYPE_ADD, idempotentKey, () -> createOrg(dto));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long orgId, SysOrgUpdateDTO dto, String idempotentKey) {
        withIdempotent(BIZ_TYPE_UPDATE, idempotentKey, () -> {
            modifyOrg(orgId, dto);
            return null;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void enable(Long orgId, String idempotentKey) {
        withIdempotent(BIZ_TYPE_STATUS, idempotentKey, () -> {
            changeStatus(orgId, OrgStatus.DISABLED, OrgStatus.ENABLED);
            return null;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void disable(Long orgId, String idempotentKey) {
        withIdempotent(BIZ_TYPE_STATUS, idempotentKey, () -> {
            changeStatus(orgId, OrgStatus.ENABLED, OrgStatus.DISABLED);
            return null;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long orgId, String idempotentKey) {
        withIdempotent(BIZ_TYPE_DELETE, idempotentKey, () -> {
            removeOrg(orgId);
            return null;
        });
    }

    @Override
    public SysOrgVO get(Long orgId) {
        SysOrg org = requireOrg(orgId);
        SysOrgVO vo = sysOrgConvert.toVO(org);
        if (org.getParentId() != null) {
            SysOrg parent = sysOrgMapper.selectById(org.getParentId());
            if (parent != null) {
                vo.setParentName(parent.getOrgName());
            }
        }
        return vo;
    }

    @Override
    public List<SysOrgVO> tree(SysOrgQueryDTO query) {
        List<SysOrg> orgs;
        if (query.getRootId() != null) {
            // 指定根机构时递归查询整棵子树，条件过滤会破坏层级，故不再按名称与状态裁剪
            orgs = sysOrgMapper.selectSubtree(query.getRootId());
        } else {
            orgs = sysOrgMapper.selectList(Wrappers.<SysOrg>lambdaQuery()
                    .eq(SysOrg::getOrgType, OrgType.INTERNAL.name())
                    .eq(query.getParentId() != null, SysOrg::getParentId, query.getParentId())
                    .like(StringUtils.hasText(query.getOrgName()), SysOrg::getOrgName, query.getOrgName())
                    .eq(StringUtils.hasText(query.getStatus()), SysOrg::getStatus, query.getStatus())
                    .orderByAsc(SysOrg::getSortNo)
                    .orderByAsc(SysOrg::getId));
        }
        return buildTree(orgs);
    }

    @Override
    public Page<SysOrgVO> pageExternal(SysOrgQueryDTO query) {
        Page<SysOrg> page = sysOrgMapper.selectPage(
                new Page<>(query.getPageNum(), query.getPageSize()),
                Wrappers.<SysOrg>lambdaQuery()
                        .eq(SysOrg::getOrgType, OrgType.EXTERNAL.name())
                        .like(StringUtils.hasText(query.getOrgCode()), SysOrg::getOrgCode, query.getOrgCode())
                        .like(StringUtils.hasText(query.getOrgName()), SysOrg::getOrgName, query.getOrgName())
                        .eq(StringUtils.hasText(query.getStatus()), SysOrg::getStatus, query.getStatus())
                        .orderByAsc(SysOrg::getSortNo)
                        .orderByAsc(SysOrg::getId));
        Page<SysOrgVO> result = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        result.setRecords(page.getRecords().stream().map(sysOrgConvert::toVO).toList());
        return result;
    }

    @Override
    public SysOrgReferenceVO references(Long orgId) {
        requireOrg(orgId);
        SysOrgReferenceVO vo = new SysOrgReferenceVO();
        vo.setOrgId(orgId);
        vo.setDepts(orgReferenceMapper.selectDepts(orgId));
        vo.setUsers(orgReferenceMapper.selectUsers(orgId));
        vo.setProducts(queryProductReferences(orgId));
        return vo;
    }

    /**
     * 新增机构：机构代码全局唯一且停用后不可复用（R-001）；外部机构平铺，禁止指定上级。
     */
    private Long createOrg(SysOrgAddDTO dto) {
        String orgType = normalizeType(dto.getOrgType());
        if (sysOrgMapper.countByOrgCode(dto.getOrgCode()) > 0) {
            throw new BizException(ErrorCode.ORG_CODE_DUPLICATED);
        }
        SysOrg entity = sysOrgConvert.toEntity(dto);
        // 主键需在写入前确定，用于生成层级路径
        entity.setId(IdWorker.getId());
        entity.setOrgType(orgType);
        entity.setStatus(OrgStatus.ENABLED.name());
        entity.setSortNo(dto.getSortNo() == null ? 0 : dto.getSortNo());
        if (OrgType.EXTERNAL.name().equals(orgType)) {
            if (dto.getParentId() != null) {
                throw new BizException(ErrorCode.ORG_PARENT_INVALID, "外部机构为平铺结构，不可指定上级机构");
            }
            applyHierarchy(entity, null);
        } else {
            applyHierarchy(entity, loadParent(dto.getParentId()));
        }
        try {
            sysOrgMapper.insert(entity);
        } catch (DuplicateKeyException ex) {
            // 唯一索引兜底，并发新增同一机构代码
            throw new BizException(ErrorCode.ORG_CODE_DUPLICATED);
        }
        return entity.getId();
    }

    /**
     * 修改机构：机构代码字段忽略更新（R-001），上级机构调整时同步刷新下级层级。
     */
    private void modifyOrg(Long orgId, SysOrgUpdateDTO dto) {
        SysOrg existing = requireOrg(orgId);
        String orgType = normalizeType(dto.getOrgType());
        if (!Objects.equals(existing.getOrgType(), orgType)) {
            throw new BizException(ErrorCode.PARAM_INVALID, "机构类型创建后不可修改");
        }
        String oldPath = existing.getOrgPath();
        Integer oldLevel = existing.getOrgLevel();
        sysOrgConvert.updateEntity(dto, existing);
        if (OrgType.EXTERNAL.name().equals(orgType)) {
            if (dto.getParentId() != null) {
                throw new BizException(ErrorCode.ORG_PARENT_INVALID, "外部机构为平铺结构，不可指定上级机构");
            }
            applyHierarchy(existing, null);
        } else {
            SysOrg parent = loadParent(dto.getParentId());
            if (parent != null && StringUtils.hasText(existing.getOrgPath())
                    && parent.getOrgPath() != null && parent.getOrgPath().startsWith(existing.getOrgPath())) {
                throw new BizException(ErrorCode.ORG_PARENT_INVALID, "上级机构不可为自身或自身下级机构");
            }
            applyHierarchy(existing, parent);
        }
        if (sysOrgMapper.updateById(existing) == 0) {
            throw new BizException(ErrorCode.OPTIMISTIC_LOCK_CONFLICT);
        }
        if (StringUtils.hasText(oldPath) && !oldPath.equals(existing.getOrgPath())) {
            sysOrgMapper.updateDescendantPath(existing.getOrgPath(), oldPath.length() + 1,
                    existing.getOrgLevel() - oldLevel, oldPath + "/%", UserContextHolder.get());
        }
    }

    /**
     * 状态流转：条件更新，未命中旧状态即判定并发冲突（R-034）。
     */
    private void changeStatus(Long orgId, OrgStatus expected, OrgStatus target) {
        SysOrg existing = requireOrg(orgId);
        if (target.name().equals(existing.getStatus())) {
            return;
        }
        if (target == OrgStatus.DISABLED
                && (orgReferenceMapper.countEnabledDepts(orgId) > 0
                || orgReferenceMapper.countEnabledPositions(orgId) > 0)) {
            throw new BizException(ErrorCode.ORG_SUB_NOT_DISABLED);
        }
        int rows = sysOrgMapper.casUpdateStatus(orgId, expected.name(), target.name(), UserContextHolder.get());
        if (rows == 0) {
            throw new BizException(ErrorCode.OPTIMISTIC_LOCK_CONFLICT);
        }
    }

    /**
     * 删除机构：被部门、用户或产品引用即拒绝，仅可停用（R-004）；删除为逻辑删除。
     */
    private void removeOrg(Long orgId) {
        requireOrg(orgId);
        if (orgReferenceMapper.countDepts(orgId) > 0 || orgReferenceMapper.countUsers(orgId) > 0
                || !queryProductReferences(orgId).isEmpty()) {
            throw new BizException(ErrorCode.ORG_REFERENCED);
        }
        if (sysOrgMapper.countChildren(orgId) > 0) {
            throw new BizException(ErrorCode.ORG_REFERENCED, "机构存在下级机构，不可删除，仅可停用");
        }
        if (sysOrgMapper.logicDeleteById(orgId, UserContextHolder.get()) == 0) {
            throw new BizException(ErrorCode.ORG_NOT_FOUND);
        }
    }

    /**
     * 产品中心引用关系：产品库为独立数据库，须由 product-service 提供 Feign 契约后接入。
     * <p>
     * [待确认] 说明书未定义产品引用机构的查询契约，当前暂无产品数据引用机构，暂返回空集合。
     */
    private List<SysOrgReferenceItemVO> queryProductReferences(Long orgId) {
        return List.of();
    }

    private SysOrg loadParent(Long parentId) {
        if (parentId == null) {
            return null;
        }
        SysOrg parent = sysOrgMapper.selectById(parentId);
        if (parent == null) {
            throw new BizException(ErrorCode.ORG_NOT_FOUND, "上级机构不存在");
        }
        if (OrgType.EXTERNAL.name().equals(parent.getOrgType())) {
            throw new BizException(ErrorCode.ORG_PARENT_INVALID, "外部机构不可作为上级机构");
        }
        return parent;
    }

    /**
     * 计算层级与层级路径：根机构层级为 1，路径为 /id。
     */
    private void applyHierarchy(SysOrg entity, SysOrg parent) {
        if (parent == null) {
            entity.setParentId(null);
            entity.setOrgLevel(1);
            entity.setOrgPath("/" + entity.getId());
            return;
        }
        int parentLevel = parent.getOrgLevel() == null ? 1 : parent.getOrgLevel();
        entity.setParentId(parent.getId());
        entity.setOrgLevel(parentLevel + 1);
        entity.setOrgPath(parent.getOrgPath() + "/" + entity.getId());
    }

    private SysOrg requireOrg(Long orgId) {
        SysOrg org = orgId == null ? null : sysOrgMapper.selectById(orgId);
        if (org == null) {
            throw new BizException(ErrorCode.ORG_NOT_FOUND);
        }
        return org;
    }

    private List<SysOrgVO> buildTree(List<SysOrg> orgs) {
        Map<Long, SysOrgVO> indexed = new LinkedHashMap<>();
        for (SysOrg org : orgs) {
            SysOrgVO vo = sysOrgConvert.toVO(org);
            vo.setChildren(new ArrayList<>());
            indexed.put(vo.getId(), vo);
        }
        List<SysOrgVO> roots = new ArrayList<>();
        for (SysOrgVO vo : indexed.values()) {
            SysOrgVO parent = vo.getParentId() == null ? null : indexed.get(vo.getParentId());
            if (parent == null) {
                roots.add(vo);
            } else {
                parent.getChildren().add(vo);
            }
        }
        return roots;
    }

    private String normalizeType(String orgType) {
        if (!StringUtils.hasText(orgType)) {
            throw new BizException(ErrorCode.PARAM_MISSING, "机构类型不能为空");
        }
        String normalized = orgType.trim().toUpperCase(Locale.ROOT);
        if (!OrgType.INTERNAL.name().equals(normalized) && !OrgType.EXTERNAL.name().equals(normalized)) {
            throw new BizException(ErrorCode.PARAM_INVALID, "机构类型只能为 INTERNAL 或 EXTERNAL");
        }
        return normalized;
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
