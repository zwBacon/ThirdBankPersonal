package com.target.ufs.iam.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.target.ufs.common.core.exception.BizException;
import com.target.ufs.iam.common.CfgErrorCode;
import com.target.ufs.iam.entity.RoleEntity;
import com.target.ufs.iam.entity.UserEntity;
import com.target.ufs.iam.entity.UserRoleEntity;
import com.target.ufs.iam.mapper.RoleMapper;
import com.target.ufs.iam.mapper.UserMapper;
import com.target.ufs.iam.mapper.UserRoleMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AdminGuard {

    private final AuthService authService;
    private final UserMapper userMapper;
    private final UserRoleMapper userRoleMapper;
    private final RoleMapper roleMapper;

    public Long requireAdmin(String authorization) {
        Long userId = authService.currentUserIdOrNull(authorization);
        if (userId == null) {
            throw new BizException(CfgErrorCode.FORBIDDEN);
        }
        UserEntity user = userMapper.selectById(userId);
        if (user == null || !"ACTIVE".equals(user.getStatus())) {
            throw new BizException(CfgErrorCode.FORBIDDEN);
        }
        if (Integer.valueOf(1).equals(user.getIsSuperAdmin())) {
            return userId;
        }
        List<Long> roleIds = userRoleMapper.selectList(Wrappers.<UserRoleEntity>lambdaQuery()
                        .eq(UserRoleEntity::getUserId, userId))
                .stream().map(UserRoleEntity::getRoleId).toList();
        if (roleIds.isEmpty()) {
            throw new BizException(CfgErrorCode.FORBIDDEN);
        }
        Long count = roleMapper.selectCount(Wrappers.<RoleEntity>lambdaQuery()
                .in(RoleEntity::getId, roleIds)
                .in(RoleEntity::getRoleCode, List.of("SYS_ADMIN", "PLATFORM_SUPER_ADMIN")));
        if (count == 0) {
            throw new BizException(CfgErrorCode.FORBIDDEN, "仅系统管理员可修改业务中心配置");
        }
        return userId;
    }
}
