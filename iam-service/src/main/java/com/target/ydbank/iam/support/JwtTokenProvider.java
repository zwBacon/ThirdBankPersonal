package com.target.ydbank.iam.support;

import com.target.ydbank.iam.config.JwtProperties;
import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import com.target.ydbank.iam.core.contract.dto.ConfigUserDTO;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.UUID;

/**
 * JWT 令牌签发与解析。
 * <p>
 * 载荷契约与 gateway-service 共用（《安全与认证》7.3）：
 * {@code userId}、{@code username}、{@code roleCode}、{@code superAdmin}、{@code moduleScopes}、{@code jti}、{@code exp}；
 * 首登受限令牌额外携带 {@code restricted=true}。
 */
@Component
public class JwtTokenProvider {

    /** 用户 ID */
    public static final String CLAIM_USER_ID = "userId";

    /** 用户名快照 */
    public static final String CLAIM_USERNAME = "username";

    /** 主角色编码 */
    public static final String CLAIM_ROLE_CODE = "roleCode";

    /** 是否超级管理员 */
    public static final String CLAIM_SUPER_ADMIN = "superAdmin";

    /** 可管理模块范围 */
    public static final String CLAIM_MODULE_SCOPES = "moduleScopes";

    /** 首登受限标识：仅可访问 /iam/change-password */
    public static final String CLAIM_RESTRICTED = "restricted";

    private final JwtProperties jwtProperties;

    private volatile SecretKey signingKey;

    private volatile String signingSecret;

    public JwtTokenProvider(JwtProperties jwtProperties) {
        this.jwtProperties = jwtProperties;
    }

    /**
     * 签发 accessToken，受限令牌只允许访问改密接口。
     */
    public IssuedToken issue(ConfigUserDTO user, boolean restricted) {
        Duration ttl = restricted ? jwtProperties.getRestrictedTokenTtl() : jwtProperties.getAccessTokenTtl();
        Instant issuedAt = Instant.now();
        Instant expiresAt = issuedAt.plus(ttl);
        String tokenId = UUID.randomUUID().toString().replace("-", "");
        String roleCode = primaryRoleCode(user);
        List<String> moduleScopes = user.getModuleScopes() == null ? List.of() : List.copyOf(user.getModuleScopes());
        String token = Jwts.builder()
                .id(tokenId)
                .subject(String.valueOf(user.getUserId()))
                .claim(CLAIM_USER_ID, user.getUserId())
                .claim(CLAIM_USERNAME, user.getUsername())
                .claim(CLAIM_ROLE_CODE, roleCode)
                .claim(CLAIM_SUPER_ADMIN, Boolean.TRUE.equals(user.getSuperAdmin()))
                .claim(CLAIM_MODULE_SCOPES, moduleScopes)
                .claim(CLAIM_RESTRICTED, restricted)
                .issuedAt(Date.from(issuedAt))
                .expiration(Date.from(expiresAt))
                .signWith(signingKey())
                .compact();
        return new IssuedToken(token, tokenId, expiresAt.toEpochMilli(), ttl.toSeconds());
    }

    /**
     * 校验签名与有效期并解析令牌。
     *
     * @throws BizException 令牌过期或非法
     */
    public TokenClaims parse(String token) {
        Claims claims;
        try {
            claims = Jwts.parser()
                    .verifyWith(signingKey())
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
        } catch (ExpiredJwtException ex) {
            throw new BizException(ErrorCode.TOKEN_EXPIRED);
        } catch (JwtException | IllegalArgumentException ex) {
            throw new BizException(ErrorCode.TOKEN_INVALID);
        }
        Long userId = toLong(claims.get(CLAIM_USER_ID));
        if (userId == null) {
            userId = toLong(claims.getSubject());
        }
        long expireAt = claims.getExpiration() == null ? 0L : claims.getExpiration().getTime();
        boolean restricted = Boolean.TRUE.equals(claims.get(CLAIM_RESTRICTED));
        return new TokenClaims(userId, claims.getId(), expireAt, restricted);
    }

    private SecretKey signingKey() {
        String secret = jwtProperties.getSecret();
        if (signingKey == null || !secret.equals(signingSecret)) {
            signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
            signingSecret = secret;
        }
        return signingKey;
    }

    private static String primaryRoleCode(ConfigUserDTO user) {
        List<String> roleCodes = user.getRoleCodes();
        if (roleCodes == null || roleCodes.isEmpty()) {
            return null;
        }
        for (String roleCode : roleCodes) {
            if (StringUtils.hasText(roleCode)) {
                return roleCode;
            }
        }
        return null;
    }

    private static Long toLong(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        if (value instanceof String text && StringUtils.hasText(text)) {
            try {
                return Long.parseLong(text.trim());
            } catch (NumberFormatException ex) {
                return null;
            }
        }
        return null;
    }

    /**
     * 签发结果。
     *
     * @param token     JWT 字符串
     * @param tokenId   令牌唯一标识（jti），黑名单键使用
     * @param expireAt  过期时间（毫秒时间戳）
     * @param expiresIn 有效期（秒）
     */
    public record IssuedToken(String token, String tokenId, long expireAt, long expiresIn) {
    }

    /**
     * 解析结果。
     *
     * @param userId     用户 ID
     * @param tokenId    令牌唯一标识（jti）
     * @param expireAt   过期时间（毫秒时间戳）
     * @param restricted 是否首登受限令牌
     */
    public record TokenClaims(Long userId, String tokenId, long expireAt, boolean restricted) {
    }
}
