package com.target.ufs.product.common.context;

import com.target.ufs.common.core.constant.HeaderConstants;
import com.target.ufs.common.core.util.GatewayHeaderUtils;
import com.target.ufs.product.config.properties.ProductBizProperties;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Arrays;
import java.util.List;

/**
 * 操作人上下文。
 *
 * <p><b>数据源优先级</b>：</p>
 * <ol>
 *   <li>请求上下文 + 网关透传 header（{@code X-User-Id / X-User-Name / X-User-Role / X-User-Org-Code / X-User-Permissions}）</li>
 *   <li>无请求上下文（定时任务 / 单测 / @Async 未传递）/ header 缺失 → 回退 {@link ProductBizProperties} 默认值</li>
 * </ol>
 *
 * <p><b>@Async 场景说明</b>：Spring 的 {@code RequestContextHolder} 默认不传播到子线程，
 * {@code getRequestAttributes()} 在子线程返回 null，本类会自动回退到默认操作人。</p>
 *
 * <p><b>v2.0.0 变更</b>：</p>
 * <ul>
 *   <li>新增 {@link #getOrgCode()}（数据权限 §3.12）</li>
 *   <li>新增 {@link #hasPermission(String)}（状态机 §11.4 / 数据权限 §3.12）</li>
 * </ul>
 *
 * @deprecated 待迁移 到 common-core（TODO：抽象 UserContext 接口 + Starter 提供实现）
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UserContext {

    /** v2.0.0 数据权限头名（待 bank-common 补 HeaderConstants.X_USER_ORG_CODE 常量后切换） */
    private static final String HEADER_ORG_CODE = "X-User-Org-Code";

    /** v2.0.0 权限头名（待 bank-common 补 HeaderConstants.X_USER_PERMISSIONS 常量后切换） */
    private static final String HEADER_PERMISSIONS = "X-User-Permissions";

    private final ProductBizProperties props;

    /**
     * 数字型操作人 ID。
     * <p>优先读 {@code X-User-Id}；无法解析为 Long 时回退 {@code props.defaultOperatorId}。</p>
     */
    public Long getOperatorId() {
        String raw = currentUserId();
        if (StringUtils.hasText(raw)) {
            try {
                return Long.valueOf(raw.trim());
            } catch (NumberFormatException e) {
                log.warn("X-User-Id 非数字: {}, 回退默认操作人", raw);
            }
        }
        return Long.valueOf(props.getDefaultOperatorId());
    }

    /** 字符串型操作人 ID（审计字段用） */
    public String getOperatorIdStr() {
        String raw = currentUserId();
        return StringUtils.hasText(raw) ? raw.trim() : props.getDefaultOperatorId();
    }

    /** 操作人姓名（从 {@code X-User-Name} 读取并 URL 解码） */
    public String getOperatorName() {
        String decoded = GatewayHeaderUtils.decodeUserName(currentHeader(HeaderConstants.X_USER_NAME));
        return StringUtils.hasText(decoded) ? decoded : props.getDefaultOperatorName();
    }

    /** 操作人角色（从 {@code X-User-Role} 读取；缺失回退默认） */
    public String getOperatorRole() {
        String raw = currentHeader(HeaderConstants.X_USER_ROLE);
        return StringUtils.hasText(raw) ? raw.trim() : props.getDefaultOperatorRole();
    }

    /**
     * v2.0.0 新增：当前用户归属机构（数据权限）。
     * <p>从 {@code X-User-Org-Code} 读取（网关注入）；缺失返回 {@code null}（无用户身份）。</p>
     */
    public String getOrgCode() {
        String raw = currentHeader(HEADER_ORG_CODE);
        return StringUtils.hasText(raw) ? raw.trim() : null;
    }

    /**
     * v2.0.0 新增：判断当前用户是否拥有指定权限。
     * <p>从 {@code X-User-Permissions}（逗号分隔）读取；缺失返回 {@code false}。</p>
     */
    public boolean hasPermission(String permissionCode) {
        if (!StringUtils.hasText(permissionCode)) return false;
        String raw = currentHeader(HEADER_PERMISSIONS);
        if (!StringUtils.hasText(raw)) return false;
        List<String> perms = Arrays.stream(raw.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
        return perms.contains(permissionCode);
    }

    // ==================== 内部 ====================

    private String currentUserId() {
        return currentHeader(HeaderConstants.X_USER_ID);
    }

    /** 从当前请求上下文读 header；无请求返回 null（不抛异常） */
    private String currentHeader(String name) {
        HttpServletRequest req = currentRequest();
        return req == null ? null : req.getHeader(name);
    }

    private HttpServletRequest currentRequest() {
        RequestAttributes attrs = RequestContextHolder.getRequestAttributes();
        if (attrs instanceof ServletRequestAttributes sra) {
            return sra.getRequest();
        }
        return null;
    }
}
