package com.target.ufs.common.infra.web.context;

import com.target.ufs.common.core.constant.HeaderConstants;
import com.target.ufs.common.core.context.UserContext;
import com.target.ufs.common.core.util.GatewayHeaderUtils;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Arrays;
import java.util.List;

/**
 * {@link UserContext} 默认实现（S4 starter 提供）。
 *
 * <p><b>数据来源</b>：优先网关透传 header（{@code X-User-Id / X-User-Name / X-User-Role}）；
 * 无请求上下文（定时任务 / {@code @Async} 未传播 / 单测）或 header 缺失 → 回退
 * {@link UserContextProperties} 默认值。</p>
 *
 * <p><b>X-User-Name</b>：强制经 {@link GatewayHeaderUtils#decodeUserName(String)} 解码。</p>
 *
 * <p><b>装配方式</b>：由 {@code CommonInfrastructureAutoConfiguration.WebConfiguration}
 * 通过 {@code @Bean} 创建；业务服务可通过自建 {@link UserContext} Bean 覆盖
 * （{@code @ConditionalOnMissingBean(UserContext.class)} 已保护）。</p>
 *
 * @author ufs-core
 */
public final class UserContextImpl implements UserContext {

    private final UserContextProperties props;

    public UserContextImpl(UserContextProperties props) {
        this.props = props;
    }

    @Override
    public Long getOperatorId() {
        String raw = currentUserId();
        if (raw != null && !raw.isBlank()) {
            try {
                return Long.valueOf(raw.trim());
            } catch (NumberFormatException ignored) {
                // 回退默认
            }
        }
        return Long.valueOf(props.getDefaultOperatorId());
    }

    @Override
    public String getOperatorIdStr() {
        String raw = currentUserId();
        return (raw != null && !raw.isBlank()) ? raw.trim() : props.getDefaultOperatorId();
    }

    @Override
    public String getOperatorName() {
        String decoded = GatewayHeaderUtils.decodeUserName(currentHeader(HeaderConstants.X_USER_NAME));
        return (decoded != null && !decoded.isBlank()) ? decoded : props.getDefaultOperatorName();
    }

    @Override
    public String getOperatorRole() {
        String raw = currentHeader(HeaderConstants.X_USER_ROLE);
        return (raw != null && !raw.isBlank()) ? raw.trim() : props.getDefaultOperatorRole();
    }

        /** v2.0.0：X-User-Org-Code（网关注入，白名单路径无此头） */
    @Override
    public String getOrgCode() {
        String raw = currentHeader("X-User-Org-Code");
        return (raw != null && !raw.isBlank()) ? raw.trim() : null;
    }

    /** v2.0.0：X-User-Permissions（逗号分隔，网关鉴权注入） */
    @Override
    public boolean hasPermission(String permissionCode) {
        if (permissionCode == null || permissionCode.isBlank()) return false;
        String raw = currentHeader("X-User-Permissions");
        if (raw == null || raw.isBlank()) return false;
        List<String> perms = Arrays.stream(raw.split(","))
                .map(String::trim).filter(s -> !s.isEmpty()).toList();
        return perms.contains(permissionCode);
    }

    private String currentUserId() {
        return currentHeader(HeaderConstants.X_USER_ID);
    }

    private String currentHeader(String name) {
        HttpServletRequest req = currentRequest();
        return req == null ? null : req.getHeader(name);
    }

    private HttpServletRequest currentRequest() {
        RequestAttributes attrs = RequestContextHolder.getRequestAttributes();
        return attrs instanceof ServletRequestAttributes sra ? sra.getRequest() : null;
    }
}
