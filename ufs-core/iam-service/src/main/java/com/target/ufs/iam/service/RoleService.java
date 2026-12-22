package com.target.ufs.iam.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.target.ufs.common.core.exception.BizException;
import com.target.ufs.common.core.result.PageResult;
import com.target.ufs.iam.common.CfgErrorCode;
import com.target.ufs.iam.dto.CfgRequests;
import com.target.ufs.iam.entity.PositionRoleEntity;
import com.target.ufs.iam.entity.RoleEntity;
import com.target.ufs.iam.entity.RolePermissionEntity;
import com.target.ufs.iam.entity.UserEntity;
import com.target.ufs.iam.entity.UserRoleEntity;
import com.target.ufs.iam.mapper.PermissionMapper;
import com.target.ufs.iam.mapper.PositionRoleMapper;
import com.target.ufs.iam.mapper.RoleMapper;
import com.target.ufs.iam.mapper.RolePermissionMapper;
import com.target.ufs.iam.mapper.UserMapper;
import com.target.ufs.iam.mapper.UserRoleMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class RoleService {

    private static final String ACTIVE = "ACTIVE";
    private static final String DRAFT = "DRAFT";
    private static final List<String> PROTECTED_CODES =
            List.of("PLATFORM_SUPER_ADMIN", "SYS_ADMIN");
    private static final List<String> CATEGORIES = List.of("CONFIG", "APPROVAL", "GENERAL");
    private static final List<String> DATA_SCOPES =
            List.of("ALL", "ORG_AND_SUB", "ORG", "DEPT_AND_SUB", "DEPT", "SELF", "CUSTOM");

    private final RoleMapper roleMapper;
    private final RolePermissionMapper rolePermissionMapper;
    private final PermissionMapper permissionMapper;
    private final UserRoleMapper userRoleMapper;
    private final PositionRoleMapper positionRoleMapper;
    private final UserMapper userMapper;

    public List<RoleEntity> list(String appCode, String roleCategory, String status, Integer approvalEnabled) {
        return roleMapper.selectList(Wrappers.<RoleEntity>lambdaQuery()
                .eq(StringUtils.hasText(appCode), RoleEntity::getAppCode, appCode)
                .eq(StringUtils.hasText(roleCategory), RoleEntity::getRoleCategory, roleCategory)
                .eq(StringUtils.hasText(status), RoleEntity::getStatus, status)
                .eq(approvalEnabled != null, RoleEntity::getApprovalEnabled, approvalEnabled)
                .orderByAsc(RoleEntity::getSortNo)
                .orderByAsc(RoleEntity::getId));
    }

    public PageResult<RoleEntity> page(int pageNum, int pageSize, String appCode, String roleCategory,
                                       String status, Integer approvalEnabled, String keyword) {
        Page<RoleEntity> page = new Page<>(pageNum, pageSize);
        roleMapper.selectPage(page, Wrappers.<RoleEntity>lambdaQuery()
                .eq(StringUtils.hasText(appCode), RoleEntity::getAppCode, appCode)
                .eq(StringUtils.hasText(roleCategory), RoleEntity::getRoleCategory, roleCategory)
                .eq(StringUtils.hasText(status), RoleEntity::getStatus, status)
                .eq(approvalEnabled != null, RoleEntity::getApprovalEnabled, approvalEnabled)
                .and(StringUtils.hasText(keyword), w -> w
                        .like(RoleEntity::getRoleName, keyword)
                        .or().like(RoleEntity::getRoleCode, keyword))
                .orderByAsc(RoleEntity::getSortNo));
        return PageResult.of(page);
    }

    @Transactional
    public RoleEntity create(CfgRequests.RoleSaveRequest request) {
        checkDuplicate(request.getRoleCode(), null);
        String category = normalizeCategory(request.getRoleCategory());
        String status = StringUtils.hasText(request.getStatus()) ? request.getStatus() : DRAFT;
        Integer approval = resolveApproval(category, request.getApprovalEnabled());

        RoleEntity entity = new RoleEntity();
        entity.setRoleCode(request.getRoleCode().trim());
        entity.setRoleName(request.getRoleName().trim());
        entity.setRoleCategory(category);
        entity.setRoleType("SYSTEM".equals(request.getRoleType()) ? "SYSTEM" : "BUSINESS");
        entity.setAppCode(StringUtils.hasText(request.getAppCode()) ? request.getAppCode() : "PLATFORM");
        entity.setDataScope(normalizeScope(request.getDataScope()));
        entity.setApprovalEnabled(approval);
        entity.setStatus(status);
        entity.setDescription(request.getDescription());
        entity.setSortNo(request.getSortNo() == null ? 0 : request.getSortNo());
        entity.setIsDeleted(0);
        if (ACTIVE.equals(status)) {
            throw new BizException(CfgErrorCode.RULE, "角色创建后请先关联权限再启用");
        }
        roleMapper.insert(entity);
        return entity;
    }

    @Transactional
    public RoleEntity update(Long id, CfgRequests.RoleSaveRequest request) {
        RoleEntity entity = require(id);
        if (PROTECTED_CODES.contains(entity.getRoleCode())) {
            throw new BizException(CfgErrorCode.RULE, "系统内置角色不可修改");
        }
        checkDuplicate(request.getRoleCode(), id);
        String category = normalizeCategory(request.getRoleCategory());
        Integer approval = resolveApproval(category, request.getApprovalEnabled());
        String status = StringUtils.hasText(request.getStatus()) ? request.getStatus() : entity.getStatus();
        validateStatusChange(entity, status, approval);

        entity.setRoleCode(request.getRoleCode().trim());
        entity.setRoleName(request.getRoleName().trim());
        entity.setRoleCategory(category);
        if (StringUtils.hasText(request.getRoleType())) entity.setRoleType(request.getRoleType());
        if (StringUtils.hasText(request.getAppCode())) entity.setAppCode(request.getAppCode());
        entity.setDataScope(normalizeScope(request.getDataScope()));
        entity.setApprovalEnabled(approval);
        entity.setStatus(status);
        entity.setDescription(request.getDescription());
        entity.setSortNo(request.getSortNo() == null ? entity.getSortNo() : request.getSortNo());
        roleMapper.updateById(entity);
        return entity;
    }

    @Transactional
    public void delete(Long id) {
        RoleEntity role = require(id);
        if (PROTECTED_CODES.contains(role.getRoleCode())) {
            throw new BizException(CfgErrorCode.RULE, "系统内置角色不可删除");
        }
        Long userRefs = userRoleMapper.selectCount(Wrappers.<UserRoleEntity>lambdaQuery()
                .eq(UserRoleEntity::getRoleId, id));
        Long positionRefs = positionRoleMapper.selectCount(Wrappers.<PositionRoleEntity>lambdaQuery()
                .eq(PositionRoleEntity::getRoleId, id));
        if (userRefs > 0 || positionRefs > 0) {
            throw new BizException(CfgErrorCode.RULE, "角色已被岗位或用户引用，禁止删除");
        }
        roleMapper.deleteById(id);
        rolePermissionMapper.delete(Wrappers.<RolePermissionEntity>lambdaQuery()
                .eq(RolePermissionEntity::getRoleId, id));
    }

    public void updateStatus(Long id, String status) {
        RoleEntity role = require(id);
        if (PROTECTED_CODES.contains(role.getRoleCode()) && !ACTIVE.equals(status)) {
            throw new BizException(CfgErrorCode.RULE, "系统内置角色不可停用");
        }
        validateStatusChange(role, status, role.getApprovalEnabled());
        role.setStatus(status);
        roleMapper.updateById(role);
    }

    public List<Long> permissionIds(Long roleId) {
        require(roleId);
        return rolePermissionMapper.selectList(Wrappers.<RolePermissionEntity>lambdaQuery()
                        .eq(RolePermissionEntity::getRoleId, roleId))
                .stream().map(RolePermissionEntity::getPermissionId).toList();
    }

    @Transactional
    public void savePermissions(Long roleId, List<Long> permissionIds) {
        require(roleId);
        rolePermissionMapper.delete(Wrappers.<RolePermissionEntity>lambdaQuery()
                .eq(RolePermissionEntity::getRoleId, roleId));
        if (permissionIds == null || permissionIds.isEmpty()) return;
        permissionMapper.selectBatchIds(permissionIds).forEach(permission -> {
            RolePermissionEntity link = new RolePermissionEntity();
            link.setRoleId(roleId);
            link.setPermissionId(permission.getId());
            link.setPermissionCode(permission.getPermissionCode());
            rolePermissionMapper.insert(link);
        });
    }

    public PageResult<UserEntity> memberPage(Long roleId, int pageNum, int pageSize) {
        require(roleId);
        List<Long> userIds = userRoleMapper.selectList(Wrappers.<UserRoleEntity>lambdaQuery()
                        .eq(UserRoleEntity::getRoleId, roleId))
                .stream().map(UserRoleEntity::getUserId).toList();
        Page<UserEntity> page = new Page<>(pageNum, pageSize);
        if (userIds.isEmpty()) {
            page.setRecords(List.of());
            page.setTotal(0);
            return PageResult.of(page);
        }
        userMapper.selectPage(page, Wrappers.<UserEntity>lambdaQuery()
                .in(UserEntity::getId, userIds)
                .orderByAsc(UserEntity::getId));
        return PageResult.of(page);
    }

    public RoleEntity require(Long id) {
        RoleEntity entity = roleMapper.selectById(id);
        if (entity == null) throw new BizException(CfgErrorCode.NOT_FOUND);
        return entity;
    }

    private String normalizeCategory(String category) {
        String value = StringUtils.hasText(category) ? category : "GENERAL";
        if (!CATEGORIES.contains(value)) {
            throw new BizException(CfgErrorCode.RULE, "角色类别仅支持配置类、审批类、通用类");
        }
        return value;
    }

    private String normalizeScope(String scope) {
        String value = StringUtils.hasText(scope) ? scope : "SELF";
        if (!DATA_SCOPES.contains(value)) {
            throw new BizException(CfgErrorCode.RULE, "数据范围类型不合法");
        }
        return value;
    }

    private Integer resolveApproval(String category, Integer requested) {
        if (!"APPROVAL".equals(category)) return 0;
        return Integer.valueOf(1).equals(requested) ? 1 : 0;
    }

    private void validateStatusChange(RoleEntity role, String status, Integer approvalEnabled) {
        if (ACTIVE.equals(status) && !ACTIVE.equals(role.getStatus())) {
            Long permissionCount = rolePermissionMapper.selectCount(Wrappers.<RolePermissionEntity>lambdaQuery()
                    .eq(RolePermissionEntity::getRoleId, role.getId()));
            if (permissionCount == 0) {
                throw new BizException(CfgErrorCode.RULE, "角色启用前至少需要关联 1 个权限");
            }
        }
        if (!ACTIVE.equals(status) && ACTIVE.equals(role.getStatus())) {
            Long activeUsers = userRoleMapper.selectCount(Wrappers.<UserRoleEntity>lambdaQuery()
                    .eq(UserRoleEntity::getRoleId, role.getId()));
            if (activeUsers > 0) {
                throw new BizException(CfgErrorCode.RULE, "角色仍被用户引用，停用后相关用户将失去该角色权限");
            }
        }
        if (Integer.valueOf(1).equals(approvalEnabled) && !"APPROVAL".equals(role.getRoleCategory())) {
            throw new BizException(CfgErrorCode.RULE, "仅审批类角色可授予审批资格");
        }
    }

    private void checkDuplicate(String roleCode, Long excludeId) {
        RoleEntity exist = roleMapper.selectOne(Wrappers.<RoleEntity>lambdaQuery()
                .eq(RoleEntity::getRoleCode, roleCode));
        if (exist != null && !Objects.equals(exist.getId(), excludeId)) {
            throw new BizException(CfgErrorCode.DUPLICATE);
        }
    }
}
