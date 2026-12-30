package com.target.ydbank.iam.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * 认证基础 Bean 配置。
 */
@Configuration
public class IamBeanConfig {

    /**
     * 密码哈希器：BCrypt 存储，任何接口禁止回显明文或密文。
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
