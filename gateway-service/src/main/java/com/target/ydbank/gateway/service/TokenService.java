package com.target.ydbank.gateway.service;

import com.target.ydbank.gateway.config.SecurityProperties;
import com.target.ydbank.gateway.domain.UserContext;
import com.target.ydbank.gateway.support.GatewayCacheKeys;
import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import reactor.core.publisher.Mono;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HexFormat;
import java.util.List;

/**
 * 令牌服务：校验 JWT 签名与有效期、解析用户上下文、查询 Redis 黑名单。
 * <p>
 * 令牌载荷契约（与 iam-service 共用，依据《安全与认证》7.3）：
 * <pre>
 * userId       用户 ID
 * username     用户名快照
 * roleCode     角色编码
 * superAdmin   是否超级管理员（布尔或 0/1）
 * moduleScopes 可管理模块范围（数组或逗号分隔字符串）
 * jti          令牌唯一标识，用于登出黑名单
 * exp          过期时间
 * </pre>
 */
@Service
public class TokenService {

    private static final String CLAIM_USER_ID = "userId";
    private static final String CLAIM_USERNAME = "username";
    private static final String CLAIM_ROLE_CODE = "roleCode";
    private static final String CLAIM_SUPER_ADMIN = "superAdmin";
    private static final String CLAIM_MODULE_SCOPES = "moduleScopes";

    private final SecurityProperties securityProperties;
    private final ReactiveStringRedisTemplate redisTemplate;

    private volatile SecretKey signingKey;
    private volatile String signingSecret;

    public TokenService(SecurityProperties securityProperties, ReactiveStringRedisTemplate redisTemplate) {
        this.securityProperties = securityProperties;
        this.redisTemplate = redisTemplate;
    }

    /**
     * 校验签名与有效期并解析用户上下文。
     *
     * @throws BizException 令牌过期或非法
     */
    public UserContext parse(String token) {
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
        if (userId == null) {
            throw new BizException(ErrorCode.TOKEN_INVALID);
        }
        String tokenId = StringUtils.hasText(claims.getId()) ? claims.getId() : sha256(token);
        long expireAt = claims.getExpiration() == null ? 0L : claims.getExpiration().getTime();
        return new UserContext(
                userId,
                toText(claims.get(CLAIM_USERNAME)),
                toText(claims.get(CLAIM_ROLE_CODE)),
                toBoolean(claims.get(CLAIM_SUPER_ADMIN)),
                toScopes(claims.get(CLAIM_MODULE_SCOPES)),
                tokenId,
                expireAt);
    }

    /**
     * 查询 accessToken 黑名单，Redis 不可用时按认证失败处理，不放行。
     */
    public Mono<Boolean> isBlacklisted(String tokenId) {
        return redisTemplate.hasKey(GatewayCacheKeys.TOKEN_BLACKLIST_PREFIX + tokenId)
                .onErrorMap(ex -> new BizException(ErrorCode.SYSTEM_ERROR, ex));
    }

    private SecretKey signingKey() {
        String secret = securityProperties.getJwt().getSecret();
        if (signingKey == null || !secret.equals(signingSecret)) {
            signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
            signingSecret = secret;
        }
        return signingKey;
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

    private static String toText(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private static boolean toBoolean(Object value) {
        if (value instanceof Boolean bool) {
            return bool;
        }
        if (value instanceof Number number) {
            return number.intValue() == 1;
        }
        return value != null && ("true".equalsIgnoreCase(String.valueOf(value)) || "1".equals(String.valueOf(value)));
    }

    private static List<String> toScopes(Object value) {
        if (value instanceof Collection<?> collection) {
            List<String> scopes = new ArrayList<>(collection.size());
            for (Object item : collection) {
                if (item != null && StringUtils.hasText(String.valueOf(item))) {
                    scopes.add(String.valueOf(item).trim());
                }
            }
            return scopes;
        }
        if (value instanceof String text && StringUtils.hasText(text)) {
            List<String> scopes = new ArrayList<>();
            for (String item : text.split(",")) {
                if (StringUtils.hasText(item)) {
                    scopes.add(item.trim());
                }
            }
            return scopes;
        }
        return List.of();
    }

    private static String sha256(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new IllegalStateException("令牌摘要计算失败", ex);
        }
    }
}
