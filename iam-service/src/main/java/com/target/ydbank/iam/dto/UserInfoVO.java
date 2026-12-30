package com.target.ydbank.iam.dto;

import com.target.ydbank.iam.core.contract.dto.ConfigUserDTO;

/**
 * 登录响应中的用户信息，禁止包含密码明文或密文。
 */
public record UserInfoVO(
        Long userId,
        String username,
        String realName,
        Long orgId,
        Long deptId,
        Long positionId,
        String mobile,
        String email,
        String avatar) {

    public static UserInfoVO from(ConfigUserDTO user) {
        return new UserInfoVO(user.getUserId(), user.getUsername(), user.getRealName(),
                user.getOrgId(), user.getDeptId(), user.getPositionId(),
                user.getMobile(), user.getEmail(), user.getAvatar());
    }
}
