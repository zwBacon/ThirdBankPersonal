package com.target.ydbank.gateway.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 网关业务配置，来源 Nacos 配置中心，支持动态刷新。
 */
@Component("codeGatewayProperties")
@RefreshScope
@Data
@ConfigurationProperties(prefix = "ydbank.gateway")
public class GatewayProperties {

    /**
     * 免认证白名单路径，支持 Ant 风格通配。
     * 依据《安全与认证》7.5：登录、验证码、令牌刷新放行。
     */
    private List<String> whiteList = new ArrayList<>(List.of("/iam/login", "/iam/captcha", "/iam/refresh"));
}
