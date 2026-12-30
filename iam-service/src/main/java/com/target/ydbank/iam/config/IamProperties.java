package com.target.ydbank.iam.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * 认证业务配置。
 * <p>
 * 依据《安全与认证》7.1~7.4：验证码 5 分钟、连续 5 次失败锁定 15 分钟、
 * 管理员重置仅可重置为初始口令。
 */
@Component
@Data
@ConfigurationProperties(prefix = "ydbank.iam")
public class IamProperties {

    /** 初始口令，管理员重置与应急通道只可重置为该口令 */
    private String initialPassword;

    /** 图形验证码配置 */
    private Captcha captcha = new Captcha();

    /** 登录失败锁定配置 */
    private LoginLock loginLock = new LoginLock();

    @Data
    public static class Captcha {

        /** 验证码字符数 */
        private int length = 4;

        /** 有效期，存于 Redis */
        private Duration ttl = Duration.ofMinutes(5);

        /** 图片宽度 */
        private int width = 120;

        /** 图片高度 */
        private int height = 40;
    }

    @Data
    public static class LoginLock {

        /** 连续失败次数阈值 */
        private int maxFailures = 5;

        /** 锁定与计数窗口时长 */
        private Duration lockDuration = Duration.ofMinutes(15);
    }
}
