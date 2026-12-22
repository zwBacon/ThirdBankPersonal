package com.target.ufs.iam.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.common.core.exception.BizException;
import com.target.ufs.common.core.result.PageResult;
import com.target.ufs.iam.common.CfgErrorCode;
import com.target.ufs.iam.dto.CfgRequests;
import com.target.ufs.iam.dto.CfgVO;
import com.target.ufs.iam.entity.DeptEntity;
import com.target.ufs.iam.entity.OrgEntity;
import com.target.ufs.iam.entity.PositionEntity;
import com.target.ufs.iam.entity.RoleEntity;
import com.target.ufs.iam.entity.UserEntity;
import com.target.ufs.iam.entity.UserDeptEntity;
import com.target.ufs.iam.entity.UserPositionEntity;
import com.target.ufs.iam.entity.UserRoleEntity;
import com.target.ufs.iam.mapper.DeptMapper;
import com.target.ufs.iam.mapper.OrgMapper;
import com.target.ufs.iam.mapper.PositionMapper;
import com.target.ufs.iam.mapper.RoleMapper;
import com.target.ufs.iam.mapper.UserDeptMapper;
import com.target.ufs.iam.mapper.UserMapper;
import com.target.ufs.iam.mapper.UserPositionMapper;
import com.target.ufs.iam.mapper.UserRoleMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UserService {

    private static final String ACTIVE = "ACTIVE";
    private static final String DRAFT = "DRAFT";
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final UserMapper userMapper;
    private final UserRoleMapper userRoleMapper;
    private final UserPositionMapper userPositionMapper;
    private final UserDeptMapper userDeptMapper;
    private final RoleMapper roleMapper;
    private final OrgMapper orgMapper;
    private final DeptMapper deptMapper;
    private final PositionMapper positionMapper;
    private final BCryptPasswordEncoder passwordEncoder;

    public PageResult<CfgVO.UserVO> page(int pageNum, int pageSize, String appCode, Long orgId, Long deptId,
                                         Long positionId, String status, Integer approvalEnabled,
                                         String keyword) {
        Page<UserEntity> page = new Page<>(pageNum, pageSize);
        List<Long> positionUserIds = null;
        if (positionId != null) {
            positionUserIds = userPositionMapper.selectList(Wrappers.<UserPositionEntity>lambdaQuery()
                            .eq(UserPositionEntity::getPositionId, positionId))
                    .stream().map(UserPositionEntity::getUserId).toList();
            if (positionUserIds.isEmpty()) return PageResult.of(new Page<CfgVO.UserVO>(pageNum, pageSize));
        }
        userMapper.selectPage(page, Wrappers.<UserEntity>lambdaQuery()
                .eq(StringUtils.hasText(appCode), UserEntity::getAppCode, appCode)
                .eq(orgId != null, UserEntity::getMainOrgId, orgId)
                .eq(deptId != null, UserEntity::getMainDeptId, deptId)
                .in(positionUserIds != null, UserEntity::getId, positionUserIds == null ? List.of() : positionUserIds)
                .eq(StringUtils.hasText(status), UserEntity::getStatus, status)
                .eq(approvalEnabled != null, UserEntity::getApprovalEnabled, approvalEnabled)
                .and(StringUtils.hasText(keyword), w -> w
                        .like(UserEntity::getUsername, keyword)
                        .or().like(UserEntity::getRealName, keyword)
                        .or().like(UserEntity::getEmployeeNo, keyword))
                .orderByAsc(UserEntity::getId));

        Map<Long, String> orgNames = orgMapper.selectList(Wrappers.<OrgEntity>lambdaQuery())
                .stream().collect(Collectors.toMap(OrgEntity::getId, OrgEntity::getOrgName, (a, b) -> a));
        Map<Long, String> deptNames = deptMapper.selectList(Wrappers.<DeptEntity>lambdaQuery())
                .stream().collect(Collectors.toMap(DeptEntity::getId, DeptEntity::getDeptName, (a, b) -> a));
        Map<Long, String> positionNames = positionMapper.selectList(Wrappers.<PositionEntity>lambdaQuery())
                .stream().collect(Collectors.toMap(PositionEntity::getId, PositionEntity::getPositionName, (a, b) -> a));
        Map<Long, RoleEntity> roleIndex = roleMapper.selectList(Wrappers.<RoleEntity>lambdaQuery())
                .stream().collect(Collectors.toMap(RoleEntity::getId, r -> r, (a, b) -> a));

        Page<CfgVO.UserVO> result = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        result.setRecords(page.getRecords().stream()
                .map(user -> toVO(user, orgNames, deptNames, positionNames, roleIndex))
                .toList());
        return PageResult.of(result);
    }

    public CfgVO.UserVO detail(Long id) {
        return toVO(require(id), Map.of(), Map.of(), Map.of(),
                roleMapper.selectList(Wrappers.<RoleEntity>lambdaQuery())
                        .stream().collect(Collectors.toMap(RoleEntity::getId, r -> r, (a, b) -> a)));
    }

    @Transactional
    public CfgVO.UserVO create(CfgRequests.UserSaveRequest request) {
        checkDuplicate(request.getUsername(), request.getEmployeeNo(),
                request.getMobile(), request.getEmail(), null);
        validateScopeAndConsistency(request, null);
        validateRoles(request.getRoleIds(), null, null);

        UserEntity entity = new UserEntity();
        entity.setUserCode("U-" + request.getUsername().trim().toUpperCase());
        entity.setUsername(request.getUsername().trim());
        entity.setRealName(request.getRealName().trim());
        entity.setPasswordHash(passwordEncoder.encode(
                StringUtils.hasText(request.getPassword()) ? request.getPassword() : "Aurum@123456"));
        entity.setAppCode(StringUtils.hasText(request.getAppCode()) ? request.getAppCode() : "PLATFORM");
        entity.setStatus(StringUtils.hasText(request.getStatus()) ? request.getStatus() : DRAFT);
        entity.setIsSuperAdmin(0);
        entity.setMainOrgId(request.getMainOrgId());
        entity.setMainDeptId(request.getMainDeptId());
        entity.setMainPositionId(request.getMainPositionId());
        entity.setApprovalEnabled(resolveApprovalFlag(request.getApprovalEnabled(), request.getRoleIds(), null));
        entity.setUserType(StringUtils.hasText(request.getUserType()) ? request.getUserType() : "EMPLOYEE");
        entity.setEmployeeNo(request.getEmployeeNo());
        entity.setMobile(request.getMobile());
        entity.setEmail(request.getEmail());
        entity.setEffectiveStart(parseTime(request.getEffectiveStart()));
        entity.setEffectiveEnd(parseTime(request.getEffectiveEnd()));
        entity.setMfaFlag(Integer.valueOf(1).equals(request.getMfaFlag()) ? 1 : 0);
        entity.setExceptionScope(request.getExceptionScope());
        entity.setRemark(request.getRemark());
        entity.setIsDeleted(0);
        userMapper.insert(entity);

        saveRoles(entity.getId(), request.getRoleIds());
        savePositions(entity.getId(), request.getMainPositionId(), request.getPositionIds());
        saveDepts(entity.getId(), request.getMainDeptId(), request.getDeptIds());
        validateApprovalQualification(entity);
        return detail(entity.getId());
    }

    @Transactional
    public CfgVO.UserVO update(Long id, CfgRequests.UserSaveRequest request) {
        UserEntity entity = require(id);
        checkDuplicate(request.getUsername(), request.getEmployeeNo(),
                request.getMobile(), request.getEmail(), id);
        validateScopeAndConsistency(request, id);
        validateRoles(request.getRoleIds(), request.getMainPositionId(), id);
        validateAdminProtection(entity, request.getStatus());

        entity.setUsername(request.getUsername().trim());
        entity.setRealName(request.getRealName().trim());
        if (StringUtils.hasText(request.getPassword())) {
            entity.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        }
        if (StringUtils.hasText(request.getAppCode())) entity.setAppCode(request.getAppCode());
        if (StringUtils.hasText(request.getStatus())) entity.setStatus(request.getStatus());
        entity.setMainOrgId(request.getMainOrgId());
        entity.setMainDeptId(request.getMainDeptId());
        entity.setMainPositionId(request.getMainPositionId());
        entity.setApprovalEnabled(resolveApprovalFlag(request.getApprovalEnabled(), request.getRoleIds(), entity));
        if (StringUtils.hasText(request.getUserType())) entity.setUserType(request.getUserType());
        entity.setEmployeeNo(request.getEmployeeNo());
        entity.setMobile(request.getMobile());
        entity.setEmail(request.getEmail());
        entity.setEffectiveStart(parseTime(request.getEffectiveStart()));
        entity.setEffectiveEnd(parseTime(request.getEffectiveEnd()));
        entity.setMfaFlag(Integer.valueOf(1).equals(request.getMfaFlag()) ? 1 : 0);
        entity.setExceptionScope(request.getExceptionScope());
        entity.setRemark(request.getRemark());
        userMapper.updateById(entity);

        saveRoles(id, request.getRoleIds());
        savePositions(id, request.getMainPositionId(), request.getPositionIds());
        saveDepts(id, request.getMainDeptId(), request.getDeptIds());
        validateApprovalQualification(entity);
        return detail(id);
    }

    @Transactional
    public void delete(Long id) {
        UserEntity user = require(id);
        throw new BizException(CfgErrorCode.RULE,
                "用户不允许物理删除，请改为停用（" + user.getUsername() + "）");
    }

    public void updateStatus(Long id, String status, String reason) {
        UserEntity user = require(id);
        validateAdminProtection(user, status);
        user.setStatus(status);
        if (StringUtils.hasText(reason)) {
            user.setRemark(reason);
        }
        userMapper.updateById(user);
    }

    public void resetPassword(Long id, String password) {
        UserEntity user = require(id);
        user.setPasswordHash(passwordEncoder.encode(password));
        userMapper.updateById(user);
    }

    public List<Long> roleIds(Long userId) {
        return userRoleMapper.selectList(Wrappers.<UserRoleEntity>lambdaQuery()
                        .eq(UserRoleEntity::getUserId, userId))
                .stream().map(UserRoleEntity::getRoleId).toList();
    }

    @Transactional
    public void saveRoles(Long userId, List<Long> roleIds) {
        require(userId);
        userRoleMapper.delete(Wrappers.<UserRoleEntity>lambdaQuery()
                .eq(UserRoleEntity::getUserId, userId));
        if (roleIds == null || roleIds.isEmpty()) return;
        roleIds.stream().distinct().forEach(roleId -> {
            UserRoleEntity link = new UserRoleEntity();
            link.setUserId(userId);
            link.setRoleId(roleId);
            userRoleMapper.insert(link);
        });
    }

    public boolean hasApprovalQualification(Long userId) {
        UserEntity user = userMapper.selectById(userId);
        if (user == null || !ACTIVE.equals(user.getStatus())
                || !Integer.valueOf(1).equals(user.getApprovalEnabled())) {
            return false;
        }
        if (isSystemAdmin(user)) return false;
        return hasActiveRoleCategory(userId, "APPROVAL")
                && orgApprovalEnabled(user.getMainOrgId())
                && deptApprovalEnabled(user.getMainDeptId())
                && positionApprovalEnabled(user.getMainPositionId());
    }

    private void validateApprovalQualification(UserEntity user) {
        if (!Integer.valueOf(1).equals(user.getApprovalEnabled())) return;
        if (!ACTIVE.equals(user.getStatus())) {
            throw new BizException(CfgErrorCode.RULE, "用户须为启用状态才可被选为审批人");
        }
        if (isSystemAdmin(user)) {
            throw new BizException(CfgErrorCode.RULE, "系统管理员不参与业务审批");
        }
        if (!orgApprovalEnabled(user.getMainOrgId())) {
            throw new BizException(CfgErrorCode.RULE, "主机构未启用或未开放审批资格");
        }
        if (!deptApprovalEnabled(user.getMainDeptId())) {
            throw new BizException(CfgErrorCode.RULE, "主部门未启用或未开放审批资格");
        }
        if (!positionApprovalEnabled(user.getMainPositionId())) {
            throw new BizException(CfgErrorCode.RULE, "主岗位未启用或未开放审批资格");
        }
        if (!hasActiveRoleCategory(user.getId(), "APPROVAL")) {
            throw new BizException(CfgErrorCode.RULE, "用户至少需要 1 个启用中的审批类角色");
        }
    }

    private boolean orgApprovalEnabled(Long orgId) {
        OrgEntity org = orgId == null ? null : orgMapper.selectById(orgId);
        return org != null && ACTIVE.equals(org.getStatus()) && Integer.valueOf(1).equals(org.getApprovalEnabled());
    }

    private boolean deptApprovalEnabled(Long deptId) {
        DeptEntity dept = deptId == null ? null : deptMapper.selectById(deptId);
        return dept != null && ACTIVE.equals(dept.getStatus()) && Integer.valueOf(1).equals(dept.getApprovalEnabled());
    }

    private boolean positionApprovalEnabled(Long positionId) {
        PositionEntity position = positionId == null ? null : positionMapper.selectById(positionId);
        return position != null && ACTIVE.equals(position.getStatus())
                && Integer.valueOf(1).equals(position.getApprovalEnabled());
    }

    private boolean hasActiveRoleCategory(Long userId, String category) {
        List<Long> roleIds = roleIds(userId);
        if (roleIds.isEmpty()) return false;
        return roleMapper.selectCount(Wrappers.<RoleEntity>lambdaQuery()
                .in(RoleEntity::getId, roleIds)
                .eq(RoleEntity::getRoleCategory, category)
                .eq(RoleEntity::getStatus, ACTIVE)) > 0;
    }

    private boolean isSystemAdmin(UserEntity user) {
        if (Integer.valueOf(1).equals(user.getIsSuperAdmin())) return true;
        List<Long> roleIds = roleIds(user.getId());
        if (roleIds.isEmpty()) return false;
        return roleMapper.selectCount(Wrappers.<RoleEntity>lambdaQuery()
                .in(RoleEntity::getId, roleIds)
                .in(RoleEntity::getRoleCode, List.of("SYS_ADMIN", "PLATFORM_SUPER_ADMIN"))) > 0;
    }

    private Integer resolveApprovalFlag(Integer requested, List<Long> roleIds, UserEntity existing) {
        boolean wants = Integer.valueOf(1).equals(requested);
        if (existing != null && isSystemAdmin(existing)) {
            return 0;
        }
        if (roleIds != null) {
            List<RoleEntity> roles = roleIds.isEmpty() ? List.of() : roleMapper.selectBatchIds(roleIds);
            boolean configRole = roles.stream().anyMatch(r -> "CONFIG".equals(r.getRoleCategory()));
            if (configRole) return 0;
        }
        return wants ? 1 : 0;
    }

    private void validateRoles(List<Long> roleIds, Long positionId, Long userId) {
        if (roleIds == null || roleIds.isEmpty()) return;
        List<RoleEntity> roles = roleMapper.selectBatchIds(roleIds);
        boolean config = roles.stream().anyMatch(r -> "CONFIG".equals(r.getRoleCategory()));
        boolean approval = roles.stream().anyMatch(r -> "APPROVAL".equals(r.getRoleCategory()));
        if (config && approval) {
            throw new BizException(CfgErrorCode.RULE, "配置类角色与审批类角色互斥，不能同时授予同一用户");
        }
    }

    private void validateScopeAndConsistency(CfgRequests.UserSaveRequest request, Long userId) {
        if (StringUtils.hasText(request.getStatus()) && ACTIVE.equals(request.getStatus())) {
            List<Long> roleIds = request.getRoleIds();
            if (roleIds == null || roleIds.isEmpty()) {
                throw new BizException(CfgErrorCode.RULE, "用户启用前至少需要绑定 1 个启用中的角色");
            }
        }
        if (request.getMainOrgId() == null || request.getMainDeptId() == null
                || request.getMainPositionId() == null) {
            if (StringUtils.hasText(request.getStatus()) && ACTIVE.equals(request.getStatus())) {
                throw new BizException(CfgErrorCode.RULE, "用户启用前必须维护主机构、主部门与主岗位");
            }
            return;
        }
        DeptEntity dept = deptMapper.selectById(request.getMainDeptId());
        if (dept == null) throw new BizException(CfgErrorCode.RULE, "主部门不存在");
        if (!Objects.equals(dept.getOrgId(), request.getMainOrgId())) {
            throw new BizException(CfgErrorCode.RULE, "主部门必须属于主机构");
        }
        PositionEntity position = positionMapper.selectById(request.getMainPositionId());
        if (position == null) throw new BizException(CfgErrorCode.RULE, "主岗位不存在");
        if (!Objects.equals(position.getDeptId(), request.getMainDeptId())) {
            throw new BizException(CfgErrorCode.RULE, "主岗位必须属于主部门");
        }
    }

    private void validateAdminProtection(UserEntity entity, String nextStatus) {
        if (nextStatus == null || ACTIVE.equals(nextStatus)) return;
        if (!isSystemAdmin(entity)) return;
        Long activeAdmins = userMapper.selectCount(Wrappers.<UserEntity>lambdaQuery()
                .eq(UserEntity::getStatus, ACTIVE)
                .eq(UserEntity::getIsSuperAdmin, 1));
        if (activeAdmins <= 1) {
            throw new BizException(CfgErrorCode.RULE, "至少保留 1 个启用中的系统管理员用户");
        }
    }

    private void savePositions(Long userId, Long mainPositionId, List<Long> positionIds) {
        userPositionMapper.delete(Wrappers.<UserPositionEntity>lambdaQuery()
                .eq(UserPositionEntity::getUserId, userId));
        List<Long> targets = new java.util.ArrayList<>();
        if (mainPositionId != null) targets.add(mainPositionId);
        if (positionIds != null) targets.addAll(positionIds);
        targets.stream().distinct().forEach(positionId -> {
            PositionEntity position = positionMapper.selectById(positionId);
            if (position == null) return;
            UserPositionEntity link = new UserPositionEntity();
            link.setUserId(userId);
            link.setPositionId(positionId);
            link.setIsPrimary(Objects.equals(positionId, mainPositionId) ? 1 : 0);
            userPositionMapper.insert(link);
        });
    }

    private void saveDepts(Long userId, Long mainDeptId, List<Long> deptIds) {
        userDeptMapper.delete(Wrappers.<UserDeptEntity>lambdaQuery()
                .eq(UserDeptEntity::getUserId, userId));
        List<Long> targets = new java.util.ArrayList<>();
        if (mainDeptId != null) targets.add(mainDeptId);
        if (deptIds != null) targets.addAll(deptIds);
        targets.stream().distinct().forEach(deptId -> {
            DeptEntity dept = deptMapper.selectById(deptId);
            if (dept == null) return;
            UserDeptEntity link = new UserDeptEntity();
            link.setUserId(userId);
            link.setDeptId(deptId);
            link.setIsPrimary(Objects.equals(deptId, mainDeptId) ? 1 : 0);
            userDeptMapper.insert(link);
        });
    }

    private CfgVO.UserVO toVO(UserEntity user, Map<Long, String> orgNames,
                              Map<Long, String> deptNames, Map<Long, String> positionNames,
                              Map<Long, RoleEntity> roleIndex) {
        CfgVO.UserVO vo = new CfgVO.UserVO();
        vo.setId(user.getId());
        vo.setUserCode(user.getUserCode());
        vo.setUsername(user.getUsername());
        vo.setRealName(user.getRealName());
        vo.setAppCode(user.getAppCode());
        vo.setStatus(user.getStatus());
        vo.setSuperAdmin(Integer.valueOf(1).equals(user.getIsSuperAdmin()));
        vo.setMainOrgId(user.getMainOrgId());
        vo.setMainDeptId(user.getMainDeptId());
        vo.setMainPositionId(user.getMainPositionId());
        vo.setApprovalEnabled(user.getApprovalEnabled());
        vo.setUserType(user.getUserType());
        vo.setEmployeeNo(user.getEmployeeNo());
        vo.setMobile(user.getMobile());
        vo.setEmail(user.getEmail());
        vo.setEffectiveStart(user.getEffectiveStart() == null ? null : user.getEffectiveStart().format(DATE_TIME));
        vo.setEffectiveEnd(user.getEffectiveEnd() == null ? null : user.getEffectiveEnd().format(DATE_TIME));
        vo.setMfaFlag(user.getMfaFlag());
        vo.setExceptionScope(user.getExceptionScope());
        vo.setLastLoginTime(user.getLastLoginTime());
        vo.setOrgName(orgNames.get(user.getMainOrgId()));
        vo.setDeptName(deptNames.get(user.getMainDeptId()));
        vo.setPositionName(positionNames.get(user.getMainPositionId()));
        if (user.getMainOrgId() != null && vo.getOrgName() == null) {
            OrgEntity org = orgMapper.selectById(user.getMainOrgId());
            vo.setOrgName(org == null ? null : org.getOrgName());
        }
        if (user.getMainDeptId() != null && vo.getDeptName() == null) {
            DeptEntity dept = deptMapper.selectById(user.getMainDeptId());
            vo.setDeptName(dept == null ? null : dept.getDeptName());
        }
        if (user.getMainPositionId() != null && vo.getPositionName() == null) {
            PositionEntity position = positionMapper.selectById(user.getMainPositionId());
            vo.setPositionName(position == null ? null : position.getPositionName());
        }
        List<Long> roleIds = roleIds(user.getId());
        vo.setRoleIds(roleIds);
        vo.setRoleNames(roleIds.stream()
                .map(roleIndex::get)
                .filter(Objects::nonNull)
                .map(RoleEntity::getRoleName)
                .toList());
        vo.setPositionIds(userPositionMapper.selectList(Wrappers.<UserPositionEntity>lambdaQuery()
                        .eq(UserPositionEntity::getUserId, user.getId()))
                .stream().map(UserPositionEntity::getPositionId).toList());
        vo.setDeptIds(userDeptMapper.selectList(Wrappers.<UserDeptEntity>lambdaQuery()
                        .eq(UserDeptEntity::getUserId, user.getId()))
                .stream().map(UserDeptEntity::getDeptId).toList());
        return vo;
    }

    private UserEntity require(Long id) {
        UserEntity user = userMapper.selectById(id);
        if (user == null) throw new BizException(CfgErrorCode.NOT_FOUND);
        return user;
    }

    private void checkDuplicate(String username, String employeeNo, String mobile, String email, Long excludeId) {
        if (userMapper.selectCount(Wrappers.<UserEntity>lambdaQuery()
                .eq(UserEntity::getUsername, username)
                .ne(excludeId != null, UserEntity::getId, excludeId)) > 0) {
            throw new BizException(CfgErrorCode.DUPLICATE);
        }
        if (StringUtils.hasText(employeeNo) && userMapper.selectCount(Wrappers.<UserEntity>lambdaQuery()
                .eq(UserEntity::getEmployeeNo, employeeNo)
                .ne(excludeId != null, UserEntity::getId, excludeId)) > 0) {
            throw new BizException(CfgErrorCode.RULE, "员工编号已存在");
        }
        if (StringUtils.hasText(mobile) && userMapper.selectCount(Wrappers.<UserEntity>lambdaQuery()
                .eq(UserEntity::getMobile, mobile)
                .eq(UserEntity::getStatus, ACTIVE)
                .ne(excludeId != null, UserEntity::getId, excludeId)) > 0) {
            throw new BizException(CfgErrorCode.RULE, "手机号已被启用用户占用");
        }
        if (StringUtils.hasText(email) && userMapper.selectCount(Wrappers.<UserEntity>lambdaQuery()
                .eq(UserEntity::getEmail, email)
                .eq(UserEntity::getStatus, ACTIVE)
                .ne(excludeId != null, UserEntity::getId, excludeId)) > 0) {
            throw new BizException(CfgErrorCode.RULE, "邮箱已被启用用户占用");
        }
    }

    private LocalDateTime parseTime(String value) {
        if (!StringUtils.hasText(value)) return null;
        try {
            return LocalDateTime.parse(value.replace("T", " ").substring(0, Math.min(19, value.length())), DATE_TIME);
        } catch (Exception e) {
            return null;
        }
    }
}
