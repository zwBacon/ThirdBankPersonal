package com.target.ufs.iam.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.common.core.exception.BizException;
import com.target.ufs.common.core.result.PageResult;
import com.target.ufs.iam.common.CfgErrorCode;
import com.target.ufs.iam.dto.CfgRequests;
import com.target.ufs.iam.entity.DeptEntity;
import com.target.ufs.iam.entity.OrgEntity;
import com.target.ufs.iam.entity.PositionEntity;
import com.target.ufs.iam.entity.PositionRoleEntity;
import com.target.ufs.iam.entity.RoleEntity;
import com.target.ufs.iam.entity.UserEntity;
import com.target.ufs.iam.entity.UserPositionEntity;
import com.target.ufs.iam.mapper.DeptMapper;
import com.target.ufs.iam.mapper.OrgMapper;
import com.target.ufs.iam.mapper.PositionMapper;
import com.target.ufs.iam.mapper.PositionRoleMapper;
import com.target.ufs.iam.mapper.RoleMapper;
import com.target.ufs.iam.mapper.UserMapper;
import com.target.ufs.iam.mapper.UserPositionMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class PositionService {

    private static final String ACTIVE = "ACTIVE";
    private static final String DRAFT = "DRAFT";

    private final PositionMapper positionMapper;
    private final PositionRoleMapper positionRoleMapper;
    private final UserPositionMapper userPositionMapper;
    private final RoleMapper roleMapper;
    private final DeptMapper deptMapper;
    private final OrgMapper orgMapper;
    private final UserMapper userMapper;
    private final ApprovalRefClient approvalRefClient;

    public List<PositionEntity> list(Long deptId, Long orgId, String status, Integer approvalEnabled) {
        if (deptId == null && orgId != null) {
            List<Long> deptIds = deptMapper.selectList(Wrappers.<DeptEntity>lambdaQuery()
                            .eq(DeptEntity::getOrgId, orgId))
                    .stream().map(DeptEntity::getId).toList();
            if (deptIds.isEmpty()) return List.of();
            List<PositionEntity> list = positionMapper.selectList(Wrappers.<PositionEntity>lambdaQuery()
                    .in(PositionEntity::getDeptId, deptIds)
                    .eq(StringUtils.hasText(status), PositionEntity::getStatus, status)
                    .eq(approvalEnabled != null, PositionEntity::getApprovalEnabled, approvalEnabled)
                    .orderByAsc(PositionEntity::getSortNo));
            list.forEach(this::fillRefs);
            return list;
        }
        List<PositionEntity> list = positionMapper.selectList(Wrappers.<PositionEntity>lambdaQuery()
                .eq(deptId != null, PositionEntity::getDeptId, deptId)
                .eq(StringUtils.hasText(status), PositionEntity::getStatus, status)
                .eq(approvalEnabled != null, PositionEntity::getApprovalEnabled, approvalEnabled)
                .orderByAsc(PositionEntity::getSortNo));
        list.forEach(this::fillRefs);
        return list;
    }

    public PageResult<PositionEntity> page(int pageNum, int pageSize, Long deptId, Long orgId,
                                           String status, Integer approvalEnabled, String keyword) {
        Page<PositionEntity> page = new Page<>(pageNum, pageSize);
        List<Long> deptIds = null;
        if (deptId == null && orgId != null) {
            deptIds = deptMapper.selectList(Wrappers.<DeptEntity>lambdaQuery()
                            .eq(DeptEntity::getOrgId, orgId))
                    .stream().map(DeptEntity::getId).toList();
            if (deptIds.isEmpty()) return PageResult.of(page);
        }
        positionMapper.selectPage(page, Wrappers.<PositionEntity>lambdaQuery()
                .eq(deptId != null, PositionEntity::getDeptId, deptId)
                .in(deptIds != null, PositionEntity::getDeptId, deptIds == null ? List.of() : deptIds)
                .eq(StringUtils.hasText(status), PositionEntity::getStatus, status)
                .eq(approvalEnabled != null, PositionEntity::getApprovalEnabled, approvalEnabled)
                .and(StringUtils.hasText(keyword), w -> w
                        .like(PositionEntity::getPositionName, keyword)
                        .or().like(PositionEntity::getPositionCode, keyword))
                .orderByAsc(PositionEntity::getSortNo));
        page.getRecords().forEach(this::fillRefs);
        return PageResult.of(page);
    }

    @Transactional
    public PositionEntity create(CfgRequests.PositionSaveRequest request) {
        checkDuplicate(request.getPositionCode(), null);
        DeptEntity dept = requireDept(request.getDeptId());
        PositionEntity entity = new PositionEntity();
        entity.setPositionCode(request.getPositionCode().trim());
        entity.setPositionName(request.getPositionName().trim());
        entity.setDeptId(dept.getId());
        entity.setPositionLevel(request.getPositionLevel());
        entity.setApprovalEnabled(Integer.valueOf(1).equals(request.getApprovalEnabled()) ? 1 : 0);
        entity.setStatus(StringUtils.hasText(request.getStatus()) ? request.getStatus() : DRAFT);
        entity.setSortNo(request.getSortNo() == null ? 0 : request.getSortNo());
        entity.setDescription(request.getDescription());
        entity.setIsDeleted(0);
        checkApprovalFlag(entity, dept);
        if (ACTIVE.equals(entity.getStatus())) {
            List<Long> roleIds = request.getRoleIds();
            Long activeRoles = roleIds == null || roleIds.isEmpty() ? 0L
                    : roleMapper.selectCount(Wrappers.<RoleEntity>lambdaQuery()
                            .in(RoleEntity::getId, roleIds)
                            .eq(RoleEntity::getStatus, ACTIVE));
            if (activeRoles == 0) {
                throw new BizException(CfgErrorCode.RULE, "岗位启用前至少需要绑定 1 个启用中的角色");
            }
        }
        positionMapper.insert(entity);
        saveRoles(entity.getId(), request.getRoleIds());
        fillRefs(entity);
        return entity;
    }

    @Transactional
    public PositionEntity update(Long id, CfgRequests.PositionSaveRequest request) {
        PositionEntity entity = require(id);
        checkDuplicate(request.getPositionCode(), id);
        DeptEntity dept = requireDept(request.getDeptId());
        validateStatusChange(entity, request.getStatus(), request.getApprovalEnabled());

        entity.setPositionCode(request.getPositionCode().trim());
        entity.setPositionName(request.getPositionName().trim());
        entity.setDeptId(dept.getId());
        entity.setPositionLevel(request.getPositionLevel());
        entity.setApprovalEnabled(Integer.valueOf(1).equals(request.getApprovalEnabled()) ? 1 : 0);
        if (StringUtils.hasText(request.getStatus())) entity.setStatus(request.getStatus());
        entity.setSortNo(request.getSortNo() == null ? entity.getSortNo() : request.getSortNo());
        entity.setDescription(request.getDescription());
        checkApprovalFlag(entity, dept);
        positionMapper.updateById(entity);
        if (request.getRoleIds() != null) {
            saveRoles(id, request.getRoleIds());
        }
        fillRefs(entity);
        return entity;
    }

    @Transactional
    public void delete(Long id) {
        PositionEntity entity = require(id);
        Long users = userPositionMapper.selectCount(Wrappers.<UserPositionEntity>lambdaQuery()
                .eq(UserPositionEntity::getPositionId, id));
        Long mainUsers = userMapper.selectCount(Wrappers.<UserEntity>lambdaQuery()
                .eq(UserEntity::getMainPositionId, id));
        if (users > 0 || mainUsers > 0) {
            throw new BizException(CfgErrorCode.RULE, "岗位已有用户挂接，禁止删除，请先调整用户岗位");
        }
        approvalRefClient.assertNoActiveRefs("POSITION", id, "岗位");
        positionMapper.deleteById(id);
        positionRoleMapper.delete(Wrappers.<PositionRoleEntity>lambdaQuery()
                .eq(PositionRoleEntity::getPositionId, id));
    }

    public void updateStatus(Long id, String status) {
        PositionEntity entity = require(id);
        validateStatusChange(entity, status, entity.getApprovalEnabled());
        entity.setStatus(status);
        positionMapper.updateById(entity);
    }

    public List<Long> roleIds(Long positionId) {
        require(positionId);
        return positionRoleMapper.selectList(Wrappers.<PositionRoleEntity>lambdaQuery()
                        .eq(PositionRoleEntity::getPositionId, positionId))
                .stream().map(PositionRoleEntity::getRoleId).toList();
    }

    @Transactional
    public void saveRoles(Long positionId, List<Long> roleIds) {
        require(positionId);
        positionRoleMapper.delete(Wrappers.<PositionRoleEntity>lambdaQuery()
                .eq(PositionRoleEntity::getPositionId, positionId));
        if (roleIds == null || roleIds.isEmpty()) return;
        roleIds.stream().distinct().forEach(roleId -> {
            RoleEntity role = roleMapper.selectById(roleId);
            if (role == null) return;
            PositionRoleEntity link = new PositionRoleEntity();
            link.setPositionId(positionId);
            link.setRoleId(roleId);
            positionRoleMapper.insert(link);
        });
    }

    public PositionEntity require(Long id) {
        PositionEntity entity = positionMapper.selectById(id);
        if (entity == null) throw new BizException(CfgErrorCode.NOT_FOUND);
        return entity;
    }

    private void validateStatusChange(PositionEntity entity, String status, Integer approvalEnabled) {
        String next = StringUtils.hasText(status) ? status : entity.getStatus();
        if (ACTIVE.equals(next) && !ACTIVE.equals(entity.getStatus())) {
            Long activeRoles = roleMapper.selectCount(Wrappers.<RoleEntity>lambdaQuery()
                    .in(RoleEntity::getId, boundRoleIds(entity.getId()))
                    .eq(RoleEntity::getStatus, ACTIVE));
            if (activeRoles == 0) {
                throw new BizException(CfgErrorCode.RULE, "岗位启用前至少需要绑定 1 个启用中的角色");
            }
        }
        if (!ACTIVE.equals(next) && ACTIVE.equals(entity.getStatus())) {
            Long activeUsers = userPositionMapper.selectCount(Wrappers.<UserPositionEntity>lambdaQuery()
                    .eq(UserPositionEntity::getPositionId, entity.getId()));
            Long mainUsers = userMapper.selectCount(Wrappers.<UserEntity>lambdaQuery()
                    .eq(UserEntity::getMainPositionId, entity.getId())
                    .eq(UserEntity::getStatus, ACTIVE));
            if (activeUsers > 0 || mainUsers > 0) {
                throw new BizException(CfgErrorCode.RULE, "岗位存在用户挂接，禁止停用");
            }
        }
        Integer nextApproval = approvalEnabled == null ? entity.getApprovalEnabled() : approvalEnabled;
        boolean losingApproval = Integer.valueOf(1).equals(entity.getApprovalEnabled())
                && !Integer.valueOf(1).equals(nextApproval);
        boolean leavingActive = ACTIVE.equals(entity.getStatus()) && !ACTIVE.equals(next);
        if (leavingActive || losingApproval) {
            approvalRefClient.assertNoActiveRefs("POSITION", entity.getId(), "岗位");
        }
    }

    private void checkApprovalFlag(PositionEntity entity, DeptEntity dept) {
        if (!Integer.valueOf(1).equals(entity.getApprovalEnabled())) return;
        if (!ACTIVE.equals(entity.getStatus())) {
            throw new BizException(CfgErrorCode.RULE, "岗位须先启用才可开放审批资格");
        }
        if (!ACTIVE.equals(dept.getStatus()) || !Integer.valueOf(1).equals(dept.getApprovalEnabled())) {
            throw new BizException(CfgErrorCode.RULE, "所属部门未启用或未开放审批资格，岗位不可开放审批资格");
        }
        OrgEntity org = orgMapper.selectById(dept.getOrgId());
        if (org == null || !ACTIVE.equals(org.getStatus())
                || !Integer.valueOf(1).equals(org.getApprovalEnabled())) {
            throw new BizException(CfgErrorCode.RULE, "所属机构未启用或未开放审批资格，岗位不可开放审批资格");
        }
    }

    private DeptEntity requireDept(Long deptId) {
        DeptEntity dept = deptMapper.selectById(deptId);
        if (dept == null) throw new BizException(CfgErrorCode.NOT_FOUND);
        if (!ACTIVE.equals(dept.getStatus())) {
            throw new BizException(CfgErrorCode.RULE, "所属部门必须为启用状态");
        }
        return dept;
    }

    private List<Long> boundRoleIds(Long positionId) {
        List<Long> ids = positionRoleMapper.selectList(Wrappers.<PositionRoleEntity>lambdaQuery()
                        .eq(PositionRoleEntity::getPositionId, positionId))
                .stream().map(PositionRoleEntity::getRoleId).toList();
        return ids.isEmpty() ? List.of(-1L) : ids;
    }

    private void fillRefs(PositionEntity entity) {
        DeptEntity dept = deptMapper.selectById(entity.getDeptId());
        if (dept != null) {
            entity.setDeptName(dept.getDeptName());
            entity.setOrgId(dept.getOrgId());
            OrgEntity org = orgMapper.selectById(dept.getOrgId());
            entity.setOrgName(org == null ? null : org.getOrgName());
        }
        entity.setRoleIds(roleIds(entity.getId()));
        entity.setUserCount(Math.toIntExact(userPositionMapper.selectCount(
                Wrappers.<UserPositionEntity>lambdaQuery().eq(UserPositionEntity::getPositionId, entity.getId()))));
    }

    private void checkDuplicate(String code, Long excludeId) {
        PositionEntity exist = positionMapper.selectOne(Wrappers.<PositionEntity>lambdaQuery()
                .eq(PositionEntity::getPositionCode, code));
        if (exist != null && !Objects.equals(exist.getId(), excludeId)) {
            throw new BizException(CfgErrorCode.DUPLICATE);
        }
    }
}
