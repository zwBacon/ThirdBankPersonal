package com.target.ydbank.iam.dto;

import java.util.List;

/**
 * 登录响应。
 * <p>
 * 首登时 {@code firstLogin=true}、{@code restricted=true}，只返回受限令牌，前端强制跳转改密页；
 * 非首登返回 accessToken 与 refreshToken，并携带角色、菜单树、权限码与模块范围。
 *
 * @param accessToken      accessToken，首登时为受限令牌
 * @param refreshToken     refreshToken，首登时为空
 * @param tokenType        令牌类型，固定 Bearer
 * @param expiresIn        accessToken 有效期（秒）
 * @param refreshExpiresIn refreshToken 有效期（秒），首登时为 0
 * @param firstLogin       是否首次登录
 * @param restricted       令牌是否受限：仅可访问 /iam/change-password
 * @param user             用户信息
 * @param roleCodes        角色编码集合
 * @param menus            可见菜单树
 * @param permissions      权限码集合
 * @param moduleScopes     可管理模块范围
 */
public record LoginVO(
        String accessToken,
        String refreshToken,
        String tokenType,
        long expiresIn,
        long refreshExpiresIn,
        boolean firstLogin,
        boolean restricted,
        UserInfoVO user,
        List<String> roleCodes,
        List<MenuNodeVO> menus,
        List<String> permissions,
        List<String> moduleScopes) {
}
