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
import com.target.ufs.iam.entity.UserEntity;
import com.target.ufs.iam.mapper.DeptMapper;
import com.target.ufs.iam.mapper.OrgMapper;
import com.target.ufs.iam.mapper.PositionMapper;
import com.target.ufs.iam.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class DeptService {

    private static final String ACTIVE = "ACTIVE";
    private static final String DRAFT = "DRAFT";

    private final DeptMapper deptMapper;
    private final OrgMapper orgMapper;
    private final UserMapper userMapper;
    private final PositionMapper positionMapper;
    private final ApprovalRefClient approvalRefClient;

    public List<DeptEntity> list(String appCode, Long orgId, String status, Integer approvalEnabled) {
        return deptMapper.selectList(Wrappers.<DeptEntity>lambdaQuery()
                .eq(StringUtils.hasText(appCode), DeptEntity::getAppCode, appCode)
                .eq(orgId != null, DeptEntity::getOrgId, orgId)
                .eq(StringUtils.hasText(status), DeptEntity::getStatus, status)
                .eq(approvalEnabled != null, DeptEntity::getApprovalEnabled, approvalEnabled)
                .orderByAsc(DeptEntity::getSortNo)
                .orderByAsc(DeptEntity::getId));
    }

    public PageResult<DeptEntity> page(int pageNum, int pageSize, String appCode, Long orgId,
                                       String status, Integer approvalEnabled, String keyword) {
        Page<DeptEntity> page = new Page<>(pageNum, pageSize);
        deptMapper.selectPage(page, Wrappers.<DeptEntity>lambdaQuery()
                .eq(StringUtils.hasText(appCode), DeptEntity::getAppCode, appCode)
                .eq(orgId != null, DeptEntity::getOrgId, orgId)
                .eq(StringUtils.hasText(status), DeptEntity::getStatus, status)
                .eq(approvalEnabled != null, DeptEntity::getApprovalEnabled, approvalEnabled)
                .and(StringUtils.hasText(keyword), w -> w
                        .like(DeptEntity::getDeptName, keyword)
                        .or().like(DeptEntity::getDeptCode, keyword))
                .orderByAsc(DeptEntity::getSortNo));
        return PageResult.of(page);
    }

    @Transactional
    public DeptEntity create(CfgRequests.DeptSaveRequest request) {
        checkDuplicate(request.getDeptCode(), null);
        OrgEntity org = orgMapper.selectById(request.getOrgId());
        if (org == null) throw new BizException(CfgErrorCode.NOT_FOUND);
        if (!ACTIVE.equals(org.getStatus())) {
            throw new BizException(CfgErrorCode.RULE, "所属机构必须为启用状态");
        }
        checkParent(request.getParentId(), org.getId(), null);

        DeptEntity entity = new DeptEntity();
        entity.setDeptCode(request.getDeptCode().trim());
        entity.setDeptName(request.getDeptName().trim());
        entity.setAppCode(StringUtils.hasText(request.getAppCode()) ? request.getAppCode() : org.getAppCode());
        entity.setOrgId(org.getId());
        entity.setParentId(request.getParentId() == null ? 0L : request.getParentId());
        entity.setDeptType(StringUtils.hasText(request.getDeptType()) ? request.getDeptType() : "BUSINESS");
        entity.setApprovalEnabled(Integer.valueOf(1).equals(request.getApprovalEnabled()) ? 1 : 0);
        applyLeader(entity, request.getLeaderUserId(), request.getLeaderName());
        entity.setStatus(StringUtils.hasText(request.getStatus()) ? request.getStatus() : DRAFT);
        entity.setSortNo(request.getSortNo() == null ? 0 : request.getSortNo());
        entity.setRemark(request.getRemark());
        entity.setIsDeleted(0);
        checkApprovalFlag(entity, org);
        if (ACTIVE.equals(entity.getStatus())) {
            throw new BizException(CfgErrorCode.RULE, "部门启用前至少需要 1 个启用中的岗位，请先保存为草稿");
        }
        deptMapper.insert(entity);
        return entity;
    }

    @Transactional
    public DeptEntity update(Long id, CfgRequests.DeptSaveRequest request) {
        DeptEntity entity = require(id);
        checkDuplicate(request.getDeptCode(), id);
        OrgEntity org = orgMapper.selectById(request.getOrgId());
        if (org == null) throw new BizException(CfgErrorCode.NOT_FOUND);
        if (!ACTIVE.equals(org.getStatus())) {
            throw new BizException(CfgErrorCode.RULE, "所属机构必须为启用状态");
        }
        checkParent(request.getParentId(), org.getId(), id);
        validateStatusChange(entity, request.getStatus(), request.getApprovalEnabled());

        entity.setDeptCode(request.getDeptCode().trim());
        entity.setDeptName(request.getDeptName().trim());
        entity.setAppCode(StringUtils.hasText(request.getAppCode()) ? request.getAppCode() : org.getAppCode());
        entity.setOrgId(org.getId());
        entity.setParentId(request.getParentId() == null ? 0L : request.getParentId());
        entity.setDeptType(StringUtils.hasText(request.getDeptType()) ? request.getDeptType() : entity.getDeptType());
        entity.setApprovalEnabled(Integer.valueOf(1).equals(request.getApprovalEnabled()) ? 1 : 0);
        applyLeader(entity, request.getLeaderUserId(), request.getLeaderName());
        if (StringUtils.hasText(request.getStatus())) entity.setStatus(request.getStatus());
        entity.setSortNo(request.getSortNo() == null ? entity.getSortNo() : request.getSortNo());
        entity.setRemark(request.getRemark());
        checkApprovalFlag(entity, org);
        deptMapper.updateById(entity);
        return entity;
    }

    @Transactional
    public void delete(Long id) {
        DeptEntity entity = require(id);
        Long children = deptMapper.selectCount(Wrappers.<DeptEntity>lambdaQuery()
                .eq(DeptEntity::getParentId, id));
        Long positions = positionMapper.selectCount(Wrappers.<PositionEntity>lambdaQuery()
                .eq(PositionEntity::getDeptId, id));
        Long users = userMapper.selectCount(Wrappers.<UserEntity>lambdaQuery()
                .eq(UserEntity::getMainDeptId, id));
        if (children > 0 || positions > 0 || users > 0) {
            throw new BizException(CfgErrorCode.RULE, "部门下存在下级部门、岗位或用户，禁止删除，请先停用");
        }
        approvalRefClient.assertNoActiveRefs("DEPT", id, "部门");
        deptMapper.deleteById(id);
    }

    public void updateStatus(Long id, String status) {
        DeptEntity entity = require(id);
        validateStatusChange(entity, status, entity.getApprovalEnabled());
        entity.setStatus(status);
        deptMapper.updateById(entity);
    }

    public DeptEntity require(Long id) {
        DeptEntity entity = deptMapper.selectById(id);
        if (entity == null) throw new BizException(CfgErrorCode.NOT_FOUND);
        return entity;
    }

    private void validateStatusChange(DeptEntity entity, String status, Integer approvalEnabled) {
        String next = StringUtils.hasText(status) ? status : entity.getStatus();
        if (ACTIVE.equals(next) && !ACTIVE.equals(entity.getStatus())) {
            Long activePositions = positionMapper.selectCount(Wrappers.<PositionEntity>lambdaQuery()
                    .eq(PositionEntity::getDeptId, entity.getId())
                    .eq(PositionEntity::getStatus, ACTIVE));
            if (activePositions == 0) {
                throw new BizException(CfgErrorCode.RULE, "部门启用前至少需要 1 个启用中的岗位");
            }
        }
        if (!ACTIVE.equals(next) && ACTIVE.equals(entity.getStatus())) {
            Long activeChildren = deptMapper.selectCount(Wrappers.<DeptEntity>lambdaQuery()
                    .eq(DeptEntity::getParentId, entity.getId())
                    .eq(DeptEntity::getStatus, ACTIVE));
            Long activePositions = positionMapper.selectCount(Wrappers.<PositionEntity>lambdaQuery()
                    .eq(PositionEntity::getDeptId, entity.getId())
                    .eq(PositionEntity::getStatus, ACTIVE));
            Long activeUsers = userMapper.selectCount(Wrappers.<UserEntity>lambdaQuery()
                    .eq(UserEntity::getMainDeptId, entity.getId())
                    .eq(UserEntity::getStatus, ACTIVE));
            if (activeChildren > 0 || activePositions > 0 || activeUsers > 0) {
                throw new BizException(CfgErrorCode.RULE, "部门存在启用中的下级部门、岗位或用户，禁止停用");
            }
        }
        Integer nextApproval = approvalEnabled == null ? entity.getApprovalEnabled() : approvalEnabled;
        boolean losingApproval = Integer.valueOf(1).equals(entity.getApprovalEnabled())
                && !Integer.valueOf(1).equals(nextApproval);
        boolean leavingActive = ACTIVE.equals(entity.getStatus()) && !ACTIVE.equals(next);
        if (leavingActive || losingApproval) {
            approvalRefClient.assertNoActiveRefs("DEPT", entity.getId(), "部门");
        }
    }

    private void checkApprovalFlag(DeptEntity entity, OrgEntity org) {
        if (!Integer.valueOf(1).equals(entity.getApprovalEnabled())) return;
        if (!ACTIVE.equals(entity.getStatus())) {
            throw new BizException(CfgErrorCode.RULE, "部门须先启用才可开放审批资格");
        }
        if (!ACTIVE.equals(org.getStatus()) || !Integer.valueOf(1).equals(org.getApprovalEnabled())) {
            throw new BizException(CfgErrorCode.RULE, "所属机构未启用或未开放审批资格，部门不可开放审批资格");
        }
    }

    private void checkParent(Long parentId, Long orgId, Long selfId) {
        if (parentId == null || parentId == 0L) return;
        if (Objects.equals(parentId, selfId)) {
            throw new BizException(CfgErrorCode.RULE, "上级部门不能为自身");
        }
        DeptEntity parent = require(parentId);
        if (!Objects.equals(parent.getOrgId(), orgId)) {
            throw new BizException(CfgErrorCode.RULE, "上级部门须与所属机构一致");
        }
        if (parent.getParentId() != null && parent.getParentId() != 0L) {
            throw new BizException(CfgErrorCode.RULE, "部门层级最多两级");
        }
    }

    private void applyLeader(DeptEntity entity, Long leaderUserId, String leaderName) {
        entity.setLeaderUserId(leaderUserId);
        if (leaderUserId != null) {
            UserEntity user = userMapper.selectById(leaderUserId);
            entity.setLeaderName(user == null ? leaderName : user.getRealName());
        } else {
            entity.setLeaderName(leaderName);
        }
    }

    private void checkDuplicate(String deptCode, Long excludeId) {
        DeptEntity exist = deptMapper.selectOne(Wrappers.<DeptEntity>lambdaQuery()
                .eq(DeptEntity::getDeptCode, deptCode));
        if (exist != null && !Objects.equals(exist.getId(), excludeId)) {
            throw new BizException(CfgErrorCode.DUPLICATE);
        }
    }
}
