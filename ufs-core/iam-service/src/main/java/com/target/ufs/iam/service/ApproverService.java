package com.target.ufs.iam.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.target.ufs.iam.dto.CfgVO;
import com.target.ufs.iam.entity.DeptEntity;
import com.target.ufs.iam.entity.OrgEntity;
import com.target.ufs.iam.entity.PositionEntity;
import com.target.ufs.iam.entity.UserEntity;
import com.target.ufs.iam.entity.UserPositionEntity;
import com.target.ufs.iam.mapper.DeptMapper;
import com.target.ufs.iam.mapper.OrgMapper;
import com.target.ufs.iam.mapper.PositionMapper;
import com.target.ufs.iam.mapper.UserMapper;
import com.target.ufs.iam.mapper.UserPositionMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ApproverService {

    private static final String ACTIVE = "ACTIVE";

    private final OrgMapper orgMapper;
    private final DeptMapper deptMapper;
    private final PositionMapper positionMapper;
    private final UserMapper userMapper;
    private final UserPositionMapper userPositionMapper;
    private final UserService userService;

    public List<CfgVO.ApproverOrgVO> tree() {
        List<OrgEntity> orgs = orgMapper.selectList(Wrappers.<OrgEntity>lambdaQuery()
                .eq(OrgEntity::getStatus, ACTIVE)
                .eq(OrgEntity::getApprovalEnabled, 1)
                .orderByAsc(OrgEntity::getSortNo));
        List<CfgVO.ApproverOrgVO> result = new ArrayList<>();
        for (OrgEntity org : orgs) {
            CfgVO.ApproverOrgVO orgVO = new CfgVO.ApproverOrgVO();
            orgVO.setId(org.getId());
            orgVO.setOrgCode(org.getOrgCode());
            orgVO.setOrgName(org.getOrgName());
            orgVO.setOrgType(org.getOrgType());
            List<DeptEntity> depts = deptMapper.selectList(Wrappers.<DeptEntity>lambdaQuery()
                    .eq(DeptEntity::getOrgId, org.getId())
                    .eq(DeptEntity::getStatus, ACTIVE)
                    .eq(DeptEntity::getApprovalEnabled, 1)
                    .orderByAsc(DeptEntity::getSortNo));
            for (DeptEntity dept : depts) {
                CfgVO.ApproverDeptVO deptVO = new CfgVO.ApproverDeptVO();
                deptVO.setId(dept.getId());
                deptVO.setDeptCode(dept.getDeptCode());
                deptVO.setDeptName(dept.getDeptName());
                List<PositionEntity> positions = positionMapper.selectList(Wrappers.<PositionEntity>lambdaQuery()
                        .eq(PositionEntity::getDeptId, dept.getId())
                        .eq(PositionEntity::getStatus, ACTIVE)
                        .eq(PositionEntity::getApprovalEnabled, 1)
                        .orderByAsc(PositionEntity::getSortNo));
                for (PositionEntity position : positions) {
                    CfgVO.ApproverPositionVO positionVO = new CfgVO.ApproverPositionVO();
                    positionVO.setId(position.getId());
                    positionVO.setPositionCode(position.getPositionCode());
                    positionVO.setPositionName(position.getPositionName());
                    positionVO.setUsers(users(position.getId()));
                    deptVO.getPositions().add(positionVO);
                }
                orgVO.getDepts().add(deptVO);
            }
            result.add(orgVO);
        }
        return result;
    }

    public List<CfgVO.ApproverUserVO> users(Long positionId) {
        List<UserEntity> users = userMapper.selectList(Wrappers.<UserEntity>lambdaQuery()
                .eq(UserEntity::getMainPositionId, positionId)
                .eq(UserEntity::getStatus, ACTIVE)
                .eq(UserEntity::getApprovalEnabled, 1)
                .orderByAsc(UserEntity::getId));
        List<UserEntity> candidates = new ArrayList<>(users);
        List<Long> linkedIds = userPositionMapper.selectList(Wrappers.<UserPositionEntity>lambdaQuery()
                        .eq(UserPositionEntity::getPositionId, positionId))
                .stream().map(UserPositionEntity::getUserId).toList();
        if (!linkedIds.isEmpty()) {
            userMapper.selectList(Wrappers.<UserEntity>lambdaQuery()
                            .in(UserEntity::getId, linkedIds)
                            .eq(UserEntity::getStatus, ACTIVE)
                            .eq(UserEntity::getApprovalEnabled, 1))
                    .stream()
                    .filter(u -> candidates.stream().noneMatch(c -> c.getId().equals(u.getId())))
                    .forEach(candidates::add);
        }
        List<CfgVO.ApproverUserVO> result = new ArrayList<>();
        for (UserEntity user : candidates) {
            if (!userService.hasApprovalQualification(user.getId())) continue;
            CfgVO.ApproverUserVO vo = new CfgVO.ApproverUserVO();
            vo.setId(user.getId());
            vo.setUsername(user.getUsername());
            vo.setRealName(user.getRealName());
            vo.setEmployeeNo(user.getEmployeeNo());
            vo.setPositionId(positionId);
            result.add(vo);
        }
        return result;
    }

    public CfgVO.ApproverValidateVO validate(Long orgId, Long deptId, Long positionId, Long userId) {
        CfgVO.ApproverValidateVO vo = new CfgVO.ApproverValidateVO();
        List<String> messages = new ArrayList<>();
        OrgEntity org = orgId == null ? null : orgMapper.selectById(orgId);
        if (org == null || !ACTIVE.equals(org.getStatus()) || !Integer.valueOf(1).equals(org.getApprovalEnabled())) {
            messages.add("审批人机构未启用或未开放审批资格");
        }
        DeptEntity dept = deptId == null ? null : deptMapper.selectById(deptId);
        if (dept == null || !ACTIVE.equals(dept.getStatus())
                || !Integer.valueOf(1).equals(dept.getApprovalEnabled())) {
            messages.add("审批人部门未启用或未开放审批资格");
        } else if (org != null && !dept.getOrgId().equals(org.getId())) {
            messages.add("审批人部门不属于所选机构");
        }
        PositionEntity position = positionId == null ? null : positionMapper.selectById(positionId);
        if (position == null || !ACTIVE.equals(position.getStatus())
                || !Integer.valueOf(1).equals(position.getApprovalEnabled())) {
            messages.add("审批人岗位未启用或未开放审批资格");
        } else if (dept != null && !position.getDeptId().equals(dept.getId())) {
            messages.add("审批人岗位不属于所选部门");
        }
        if (userId == null) {
            messages.add("请选择审批用户");
        } else {
            UserEntity user = userMapper.selectById(userId);
            if (user == null || !ACTIVE.equals(user.getStatus())
                    || !Integer.valueOf(1).equals(user.getApprovalEnabled())) {
                messages.add("审批用户未启用或未开放审批资格");
            } else if (!userService.hasApprovalQualification(userId)) {
                messages.add("审批用户不满足审批资格（需归属该岗位并具备审批类角色）");
            }
            if (user != null && positionId != null && user.getMainPositionId() != null
                    && !user.getMainPositionId().equals(positionId)) {
                boolean nested = userPositionMapper.selectCount(Wrappers.<UserPositionEntity>lambdaQuery()
                        .eq(UserPositionEntity::getUserId, userId)
                        .eq(UserPositionEntity::getPositionId, positionId)) > 0;
                if (!nested) {
                    messages.add("审批用户未挂接在该岗位");
                }
            }
        }
        vo.setQualified(messages.isEmpty());
        vo.setMessages(messages);
        return vo;
    }
}
