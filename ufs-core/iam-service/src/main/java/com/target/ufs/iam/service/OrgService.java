package com.target.ufs.iam.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.common.core.exception.BizException;
import com.target.ufs.common.core.result.PageResult;
import com.target.ufs.iam.common.CfgErrorCode;
import com.target.ufs.iam.dto.CfgRequests;
import com.target.ufs.iam.entity.DeptEntity;
import com.target.ufs.iam.entity.OrgEntity;
import com.target.ufs.iam.entity.UserEntity;
import com.target.ufs.iam.mapper.DeptMapper;
import com.target.ufs.iam.mapper.OrgMapper;
import com.target.ufs.iam.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class OrgService {

    private static final String HEAD_OFFICE = "HEAD_OFFICE";
    private static final String BRANCH = "BRANCH";
    private static final String SUB_BRANCH = "SUB_BRANCH";
    private static final String SPECIALIZED = "SPECIALIZED";
    private static final String ACTIVE = "ACTIVE";
    private static final String DRAFT = "DRAFT";

    private final OrgMapper orgMapper;
    private final DeptMapper deptMapper;
    private final UserMapper userMapper;
    private final ApprovalRefClient approvalRefClient;

    public List<OrgEntity> list(String appCode, String orgType, String status, Integer approvalEnabled) {
        return orgMapper.selectList(Wrappers.<OrgEntity>lambdaQuery()
                .eq(StringUtils.hasText(appCode), OrgEntity::getAppCode, appCode)
                .eq(StringUtils.hasText(orgType), OrgEntity::getOrgType, orgType)
                .eq(StringUtils.hasText(status), OrgEntity::getStatus, status)
                .eq(approvalEnabled != null, OrgEntity::getApprovalEnabled, approvalEnabled)
                .orderByAsc(OrgEntity::getSortNo)
                .orderByAsc(OrgEntity::getId));
    }

    public PageResult<OrgEntity> page(int pageNum, int pageSize, String appCode, String orgType,
                                      String status, Integer approvalEnabled, String keyword) {
        Page<OrgEntity> page = new Page<>(pageNum, pageSize);
        orgMapper.selectPage(page, Wrappers.<OrgEntity>lambdaQuery()
                .eq(StringUtils.hasText(appCode), OrgEntity::getAppCode, appCode)
                .eq(StringUtils.hasText(orgType), OrgEntity::getOrgType, orgType)
                .eq(StringUtils.hasText(status), OrgEntity::getStatus, status)
                .eq(approvalEnabled != null, OrgEntity::getApprovalEnabled, approvalEnabled)
                .and(StringUtils.hasText(keyword), w -> w
                        .like(OrgEntity::getOrgName, keyword)
                        .or().like(OrgEntity::getOrgCode, keyword))
                .orderByAsc(OrgEntity::getSortNo)
                .orderByAsc(OrgEntity::getId));
        return PageResult.of(page);
    }

    @Transactional
    public OrgEntity create(CfgRequests.OrgSaveRequest request) {
        checkDuplicate(request.getOrgCode(), null);
        String orgType = StringUtils.hasText(request.getOrgType()) ? request.getOrgType() : BRANCH;
        OrgEntity parent = resolveParent(orgType, request.getParentOrgId() != null
                ? request.getParentOrgId() : request.getParentId(), null);
        checkHeadOfficeUnique(orgType, null);

        OrgEntity entity = new OrgEntity();
        entity.setOrgCode(request.getOrgCode().trim());
        entity.setOrgName(request.getOrgName().trim());
        entity.setShortName(request.getShortName());
        entity.setAppCode(StringUtils.hasText(request.getAppCode()) ? request.getAppCode() : "PLATFORM");
        entity.setOrgType(orgType);
        entity.setParentOrgId(parent == null ? null : parent.getId());
        entity.setParentId(parent == null ? 0L : parent.getId());
        entity.setOrgLevel(parent == null ? 1 : (parent.getOrgLevel() == null ? 1 : parent.getOrgLevel()) + 1);
        entity.setApprovalEnabled(Integer.valueOf(1).equals(request.getApprovalEnabled()) ? 1 : 0);
        entity.setLeaderName(request.getLeaderName());
        entity.setContactPhone(request.getContactPhone());
        entity.setAddress(request.getAddress());
        entity.setStatus(StringUtils.hasText(request.getStatus()) ? request.getStatus() : DRAFT);
        entity.setSortNo(request.getSortNo() == null ? 0 : request.getSortNo());
        entity.setRemark(request.getRemark());
        entity.setIsDeleted(0);
        checkApprovalFlag(entity);
        if (ACTIVE.equals(entity.getStatus())) {
            throw new BizException(CfgErrorCode.RULE, "机构启用前至少需要 1 个启用中的部门，请先保存为草稿");
        }
        orgMapper.insert(entity);
        entity.setOrgPath((parent == null ? "" : parent.getOrgPath()) + "/" + entity.getId());
        orgMapper.updateById(entity);
        return entity;
    }

    @Transactional
    public OrgEntity update(Long id, CfgRequests.OrgSaveRequest request) {
        OrgEntity entity = require(id);
        checkDuplicate(request.getOrgCode(), id);
        String orgType = StringUtils.hasText(request.getOrgType()) ? request.getOrgType() : entity.getOrgType();
        Long parentId = request.getParentOrgId() != null ? request.getParentOrgId() : request.getParentId();
        OrgEntity parent = resolveParent(orgType, parentId, id);
        checkHeadOfficeUnique(orgType, id);
        validateStatusChange(entity, request.getStatus(), request.getApprovalEnabled());

        String oldPath = entity.getOrgPath();
        entity.setOrgCode(request.getOrgCode().trim());
        entity.setOrgName(request.getOrgName().trim());
        entity.setShortName(request.getShortName());
        entity.setOrgType(orgType);
        entity.setParentOrgId(parent == null ? null : parent.getId());
        entity.setParentId(parent == null ? 0L : parent.getId());
        entity.setOrgLevel(parent == null ? 1 : (parent.getOrgLevel() == null ? 1 : parent.getOrgLevel()) + 1);
        entity.setApprovalEnabled(Integer.valueOf(1).equals(request.getApprovalEnabled()) ? 1 : 0);
        entity.setLeaderName(request.getLeaderName());
        entity.setContactPhone(request.getContactPhone());
        entity.setAddress(request.getAddress());
        if (StringUtils.hasText(request.getStatus())) entity.setStatus(request.getStatus());
        entity.setSortNo(request.getSortNo() == null ? entity.getSortNo() : request.getSortNo());
        entity.setRemark(request.getRemark());
        checkApprovalFlag(entity);
        entity.setOrgPath((parent == null ? "" : parent.getOrgPath()) + "/" + entity.getId());
        orgMapper.updateById(entity);
        if (!Objects.equals(oldPath, entity.getOrgPath())) {
            refreshSubtreePath(entity.getId(), entity.getOrgPath());
        }
        return entity;
    }

    @Transactional
    public void delete(Long id) {
        OrgEntity entity = require(id);
        if (HEAD_OFFICE.equals(entity.getOrgType())) {
            throw new BizException(CfgErrorCode.RULE, "总行不允许删除");
        }
        Long childOrgs = orgMapper.selectCount(Wrappers.<OrgEntity>lambdaQuery()
                .eq(OrgEntity::getParentOrgId, id));
        Long depts = deptMapper.selectCount(Wrappers.<DeptEntity>lambdaQuery()
                .eq(DeptEntity::getOrgId, id));
        Long users = userMapper.selectCount(Wrappers.<UserEntity>lambdaQuery()
                .eq(UserEntity::getMainOrgId, id));
        if (childOrgs > 0 || depts > 0 || users > 0) {
            throw new BizException(CfgErrorCode.RULE, "机构下存在下级机构、部门或用户，禁止删除，请先停用");
        }
        approvalRefClient.assertNoActiveRefs("ORG", id, "机构");
        orgMapper.deleteById(id);
    }

    public void updateStatus(Long id, String status) {
        OrgEntity entity = require(id);
        validateStatusChange(entity, status, entity.getApprovalEnabled());
        entity.setStatus(status);
        orgMapper.updateById(entity);
    }

    public OrgEntity require(Long id) {
        OrgEntity entity = orgMapper.selectById(id);
        if (entity == null) throw new BizException(CfgErrorCode.NOT_FOUND);
        return entity;
    }

    private void validateStatusChange(OrgEntity entity, String status, Integer approvalEnabled) {
        String next = StringUtils.hasText(status) ? status : entity.getStatus();
        if (ACTIVE.equals(next) && !ACTIVE.equals(entity.getStatus())) {
            Long activeDepts = deptMapper.selectCount(Wrappers.<DeptEntity>lambdaQuery()
                    .eq(DeptEntity::getOrgId, entity.getId())
                    .eq(DeptEntity::getStatus, ACTIVE));
            if (activeDepts == 0) {
                throw new BizException(CfgErrorCode.RULE, "机构启用前至少需要 1 个启用中的部门");
            }
        }
        if (!ACTIVE.equals(next) && ACTIVE.equals(entity.getStatus())) {
            if (HEAD_OFFICE.equals(entity.getOrgType())) {
                throw new BizException(CfgErrorCode.RULE, "总行不允许停用");
            }
            Long activeChildren = orgMapper.selectCount(Wrappers.<OrgEntity>lambdaQuery()
                    .eq(OrgEntity::getParentOrgId, entity.getId())
                    .eq(OrgEntity::getStatus, ACTIVE));
            Long activeDepts = deptMapper.selectCount(Wrappers.<DeptEntity>lambdaQuery()
                    .eq(DeptEntity::getOrgId, entity.getId())
                    .eq(DeptEntity::getStatus, ACTIVE));
            Long activeUsers = userMapper.selectCount(Wrappers.<UserEntity>lambdaQuery()
                    .eq(UserEntity::getMainOrgId, entity.getId())
                    .eq(UserEntity::getStatus, ACTIVE));
            if (activeChildren > 0 || activeDepts > 0 || activeUsers > 0) {
                throw new BizException(CfgErrorCode.RULE, "机构存在启用中的下级机构、部门或用户，禁止停用");
            }
        }
        Integer nextApproval = approvalEnabled == null ? entity.getApprovalEnabled() : approvalEnabled;
        boolean losingApproval = Integer.valueOf(1).equals(entity.getApprovalEnabled())
                && !Integer.valueOf(1).equals(nextApproval);
        boolean leavingActive = ACTIVE.equals(entity.getStatus()) && !ACTIVE.equals(next);
        if (leavingActive || losingApproval) {
            approvalRefClient.assertNoActiveRefs("ORG", entity.getId(), "机构");
        }
    }

    private void checkApprovalFlag(OrgEntity entity) {
        if (Integer.valueOf(1).equals(entity.getApprovalEnabled()) && !ACTIVE.equals(entity.getStatus())) {
            throw new BizException(CfgErrorCode.RULE, "机构须先启用才可开放审批资格");
        }
    }

    private OrgEntity resolveParent(String orgType, Long parentId, Long selfId) {
        if (HEAD_OFFICE.equals(orgType)) {
            return null;
        }
        if (parentId == null) {
            throw new BizException(CfgErrorCode.RULE, "请选择上级机构");
        }
        if (Objects.equals(parentId, selfId)) {
            throw new BizException(CfgErrorCode.RULE, "上级机构不能为自身");
        }
        OrgEntity parent = require(parentId);
        if (!ACTIVE.equals(parent.getStatus())) {
            throw new BizException(CfgErrorCode.RULE, "上级机构必须为启用状态");
        }
        if (BRANCH.equals(orgType) && !HEAD_OFFICE.equals(parent.getOrgType())) {
            throw new BizException(CfgErrorCode.RULE, "分行只能挂在总行下");
        }
        if (SUB_BRANCH.equals(orgType) && !BRANCH.equals(parent.getOrgType())) {
            throw new BizException(CfgErrorCode.RULE, "支行只能挂在分行下");
        }
        if (SPECIALIZED.equals(orgType) && !HEAD_OFFICE.equals(parent.getOrgType())) {
            throw new BizException(CfgErrorCode.RULE, "专营机构只能直接挂在总行下");
        }
        if (!HEAD_OFFICE.equals(orgType) && !BRANCH.equals(orgType)
                && !SUB_BRANCH.equals(orgType) && !SPECIALIZED.equals(orgType)) {
            throw new BizException(CfgErrorCode.RULE, "机构类型不合法");
        }
        if (selfId != null && parent.getOrgPath() != null && parent.getOrgPath().contains("/" + selfId)) {
            throw new BizException(CfgErrorCode.RULE, "上级机构不能为自身的下级机构");
        }
        return parent;
    }

    private void checkHeadOfficeUnique(String orgType, Long excludeId) {
        if (!HEAD_OFFICE.equals(orgType)) return;
        Long count = orgMapper.selectCount(Wrappers.<OrgEntity>lambdaQuery()
                .eq(OrgEntity::getOrgType, HEAD_OFFICE)
                .ne(excludeId != null, OrgEntity::getId, excludeId));
        if (count > 0) {
            throw new BizException(CfgErrorCode.RULE, "全系统只允许一个总行");
        }
    }

    private void refreshSubtreePath(Long parentId, String parentPath) {
        List<OrgEntity> children = orgMapper.selectList(Wrappers.<OrgEntity>lambdaQuery()
                .eq(OrgEntity::getParentOrgId, parentId));
        List<OrgEntity> buffer = new ArrayList<>();
        for (OrgEntity child : children) {
            child.setOrgPath(parentPath + "/" + child.getId());
            child.setOrgLevel(parentPath.split("/").length);
            buffer.add(child);
        }
        for (OrgEntity child : buffer) {
            orgMapper.updateById(child);
            refreshSubtreePath(child.getId(), child.getOrgPath());
        }
    }

    private void checkDuplicate(String orgCode, Long excludeId) {
        OrgEntity exist = orgMapper.selectOne(Wrappers.<OrgEntity>lambdaQuery()
                .eq(OrgEntity::getOrgCode, orgCode));
        if (exist != null && !Objects.equals(exist.getId(), excludeId)) {
            throw new BizException(CfgErrorCode.DUPLICATE);
        }
    }
}
