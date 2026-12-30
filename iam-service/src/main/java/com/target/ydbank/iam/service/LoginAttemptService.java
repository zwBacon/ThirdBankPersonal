package com.target.ydbank.iam.service;

import com.target.ydbank.iam.config.IamProperties;
import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import com.target.ydbank.iam.support.IamCacheKeys;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

/**
 * 登录失败锁定：连续 5 次失败锁定账号 15 分钟，计数与锁定标记均存 Redis。
 * <p>
 * 依据《安全与认证》7.3。登录成功后立即清除计数。
 */
@Service
public class LoginAttemptService {

    private static final Logger log = LoggerFactory.getLogger(LoginAttemptService.class);

    private final StringRedisTemplate redisTemplate;

    private final IamProperties iamProperties;

    public LoginAttemptService(StringRedisTemplate redisTemplate, IamProperties iamProperties) {
        this.redisTemplate = redisTemplate;
        this.iamProperties = iamProperties;
    }

    /**
     * 校验账号是否处于锁定期。
     *
     * @throws BizException 已锁定
     */
    public void ensureNotLocked(String username) {
        if (isLocked(username)) {
            throw new BizException(ErrorCode.ACCOUNT_LOCKED);
        }
    }

    public boolean isLocked(String username) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(lockKey(username)));
    }

    /**
     * 记录一次凭证失败，达到阈值即锁定账号。
     *
     * @return 当前连续失败次数
     */
    public long onFailure(String username) {
        IamProperties.LoginLock policy = iamProperties.getLoginLock();
        Duration window = policy.getLockDuration();
        String failKey = failKey(username);
        Long count = redisTemplate.opsForValue().increment(failKey);
        if (count == null) {
            return 0L;
        }
        if (count == 1L) {
            redisTemplate.expire(failKey, window);
        }
        if (count >= policy.getMaxFailures()) {
            redisTemplate.opsForValue().set(lockKey(username), "1", window);
            redisTemplate.delete(failKey);
            log.warn("账号连续登录失败达到阈值已锁定 username={} failures={} lockDuration={}",
                    username, count, window);
        }
        return count;
    }

    /**
     * 登录成功，清除失败计数与锁定标记。
     */
    public void onSuccess(String username) {
        redisTemplate.delete(failKey(username));
        redisTemplate.delete(lockKey(username));
    }

    private static String failKey(String username) {
        return IamCacheKeys.LOGIN_FAIL_PREFIX + username;
    }

    private static String lockKey(String username) {
        return IamCacheKeys.LOGIN_LOCK_PREFIX + username;
    }
}
