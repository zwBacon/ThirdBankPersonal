package com.target.ydbank.gateway.support;

import com.target.ydbank.gateway.config.SecurityProperties;
import com.target.ydbank.gateway.domain.UserContext;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;

/**
 * 用户上下文签名器。
 * <p>
 * 网关签发上下文时按固定顺序拼接待签串并计算 HMAC-SHA256（十六进制小写），
 * 下游服务使用同一密钥重算比对，并校验签发时间戳在有效期内，防止伪造与重放。
 */
@Component
public class ContextSigner {

    private static final String ALGORITHM = "HmacSHA256";

    private final SecurityProperties securityProperties;

    public ContextSigner(SecurityProperties securityProperties) {
        this.securityProperties = securityProperties;
    }

    /**
     * 构造待签串：userId|roleCode|superAdmin|moduleScopes|moduleCode|timestamp
     */
    public String canonical(UserContext context, String moduleCode, long timestamp) {
        return String.join("|",
                String.valueOf(context.userId()),
                context.roleCode() == null ? "" : context.roleCode(),
                context.superAdmin() ? "1" : "0",
                context.moduleScopesText(),
                moduleCode == null ? "" : moduleCode,
                String.valueOf(timestamp));
    }

    public String sign(String canonical) {
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(new SecretKeySpec(
                    securityProperties.getContext().getSecret().getBytes(StandardCharsets.UTF_8), ALGORITHM));
            byte[] digest = mac.doFinal(canonical.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (Exception ex) {
            throw new IllegalStateException("用户上下文签名失败", ex);
        }
    }
}
