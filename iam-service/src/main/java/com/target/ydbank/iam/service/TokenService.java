package com.target.ydbank.iam.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.target.ydbank.iam.config.JwtProperties;
import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import com.target.ydbank.iam.core.contract.dto.ConfigUserDTO;
import com.target.ydbank.iam.support.IamCacheKeys;
import com.target.ydbank.iam.support.JwtTokenProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.security.SecureRandom;
import java.time.Duration;
import java.util.HexFormat;

/**
 * 令牌管理：accessToken 签发、refreshToken 存储与轮换、登出黑名单。
 * <p>
 * 依据《安全与认证》7.3：
 * accessToken 30 分钟，refreshToken 7 天并存于 Redis；
 * 刷新时旧 refreshToken 立即失效；登出时 accessToken 写入黑名单，TTL 等于剩余有效期。
 */
@Service
public class TokenService {

    private static final Logger log = LoggerFactory.getLogger(TokenService.class);

    private static final SecureRandom RANDOM = new SecureRandom();

    private final JwtTokenProvider jwtTokenProvider;

    private final JwtProperties jwtProperties;

    private final StringRedisTemplate redisTemplate;

    private final ObjectMapper objectMapper;

    public TokenService(JwtTokenProvider jwtTokenProvider, JwtProperties jwtProperties,
                        StringRedisTemplate redisTemplate, ObjectMapper objectMapper) {
        this.jwtTokenProvider = jwtTokenProvider;
        this.jwtProperties = jwtProperties;
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
    }

    /**
     * 签发 accessToken，首登签发受限令牌。
     */
    public JwtTokenProvider.IssuedToken issueAccessToken(ConfigUserDTO user, boolean restricted) {
        return jwtTokenProvider.issue(user, restricted);
    }

    /**
     * 签发 refreshToken：不透明随机串，会话记录写入 Redis。
     */
    public String issueRefreshToken(Long userId, String username, Long sessionId) {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String refreshToken = HexFormat.of().formatHex(bytes);
        RefreshRecord record = new RefreshRecord(userId, username, sessionId);
        try {
            redisTemplate.opsForValue().set(IamCacheKeys.REFRESH_TOKEN_PREFIX + refreshToken,
                    objectMapper.writeValueAsString(record), jwtProperties.getRefreshTokenTtl());
        } catch (JsonProcessingException ex) {
            throw new BizException(ErrorCode.SYSTEM_ERROR, ex);
        }
        return refreshToken;
    }

    /**
     * 消费 refreshToken：取出并立即删除，实现旧令牌一次性失效。
     *
     * @return 无效或过期时返回 null
     */
    public RefreshRecord consumeRefreshToken(String refreshToken) {
        if (!StringUtils.hasText(refreshToken)) {
            return null;
        }
        String value = redisTemplate.opsForValue()
                .getAndDelete(IamCacheKeys.REFRESH_TOKEN_PREFIX + refreshToken.trim());
        if (value == null) {
            return null;
        }
        try {
            return objectMapper.readValue(value, RefreshRecord.class);
        } catch (JsonProcessingException ex) {
            log.warn("refreshToken 会话记录解析失败", ex);
            return null;
        }
    }

    /**
     * 删除 refreshToken，登出时使用。
     */
    public void revokeRefreshToken(String refreshToken) {
        if (StringUtils.hasText(refreshToken)) {
            redisTemplate.delete(IamCacheKeys.REFRESH_TOKEN_PREFIX + refreshToken.trim());
        }
    }

    /**
     * accessToken 写入黑名单，TTL 等于剩余有效期。
     */
    public void blacklist(String accessToken) {
        if (!StringUtils.hasText(accessToken)) {
            return;
        }
        JwtTokenProvider.TokenClaims claims;
        try {
            claims = jwtTokenProvider.parse(accessToken);
        } catch (BizException ex) {
            // 已过期或非法令牌无需拉黑
            return;
        }
        long remainMillis = claims.expireAt() - System.currentTimeMillis();
        if (remainMillis <= 0 || !StringUtils.hasText(claims.tokenId())) {
            return;
        }
        redisTemplate.opsForValue()
                .set(IamCacheKeys.TOKEN_BLACKLIST_PREFIX + claims.tokenId(), "1", Duration.ofMillis(remainMillis));
    }

    public long accessTokenTtlSeconds() {
        return jwtProperties.getAccessTokenTtl().toSeconds();
    }

    public long refreshTokenTtlSeconds() {
        return jwtProperties.getRefreshTokenTtl().toSeconds();
    }

    /**
     * refreshToken 会话记录。
     *
     * @param userId    用户 ID
     * @param username  用户名
     * @param sessionId 会话 ID
     */
    public record RefreshRecord(Long userId, String username, Long sessionId) {
    }
}
