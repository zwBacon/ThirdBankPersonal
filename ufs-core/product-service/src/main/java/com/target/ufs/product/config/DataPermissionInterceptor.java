package com.target.ufs.product.config;

import com.baomidou.mybatisplus.core.conditions.AbstractWrapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.target.ufs.common.core.exception.BizException;
import com.target.ufs.product.common.context.UserContext;
import com.target.ufs.product.common.enums.ErrorCodeEnum;
import com.target.ufs.product.entity.product.AurumProduct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * 数据权限拦截器（v2.0.0 新增，PRODUCT_BACKEND v2.0.1 §3.12）。
 *
 * <p><b>规则</b>：</p>
 * <ul>
 *   <li>字段：{@code aurum_product.owner_org_code} / {@code owner_dept_code}</li>
 *   <li>头来源：{@code X-User-Org-Code}（网关注入，§5.6）</li>
 *   <li>默认过滤：{@code GET /products/page}（#3）按 {@code X-User-Org-Code} 过滤</li>
 *   <li>跨机构：{@code ?crossOrg=true} + 用户需有 {@code product:view:cross-org} 权限</li>
 *   <li>单条校验：{@code GET/PUT /products/{id}}（#4 / #7）校验 {@code owner_org_code} 或跨机构权限</li>
 * </ul>
 *
 * <p><b>无 org 信息时策略</b>：保守拒绝（查不到数据 / 抛 FORBIDDEN），避免数据越权。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataPermissionInterceptor {

    /**
     * 跨机构查询权限码
     */
    public static final String PERM_VIEW_CROSS_ORG = "product:view:cross-org";

    private final UserContext userContext;

    /**
     * 校验当前用户是否有权访问该产品（owner_org_code）。
     *
     * <p>放行条件：用户有 {@code product:view:cross-org} 权限，或 {@code ownerOrgCode} 与当前用户机构一致。</p>
     *
     * @param productId    产品 ID（用于日志 / 未来扩展）
     * @param ownerOrgCode 产品归属机构
     * @throws BizException {@code P4030} 无权限访问
     */
    public void checkProductAccess(Long productId, String ownerOrgCode) {
        // 跨机构权限用户直接放行
        if (userContext.hasPermission(PERM_VIEW_CROSS_ORG)) {
            return;
        }
        String userOrgCode = userContext.getOrgCode();
        if (userOrgCode == null || !Objects.equals(userOrgCode, ownerOrgCode)) {
            log.warn("数据权限拒绝: productId={}, ownerOrgCode={}, userOrgCode={}",
                productId, ownerOrgCode, userOrgCode);
            throw new BizException(ErrorCodeEnum.FORBIDDEN);
        }
    }

    /**
     * 自动追加 {@code owner_org_code} 过滤（除非 crossOrg=true 且有权限）。
     * 同时支持 {@link LambdaQueryWrapper}
     *
     * @param wrapper  AurumProduct 查询 wrapper
     * @param crossOrg 是否请求跨机构查询
     */
    public void applyOrgFilter(AbstractWrapper<AurumProduct, ?, ?> wrapper, boolean crossOrg) {
        if (crossOrg && userContext.hasPermission(PERM_VIEW_CROSS_ORG)) {
            return;  // 跨机构查询，不加过滤
        }
        String userOrgCode = userContext.getOrgCode();
        if (userOrgCode == null) {
            // 无 org 信息（如本地无网关场景）：保守过滤为不可能匹配的值，避免全量泄露
            wrapper.apply("owner_org_code = {0}", "__NO_ORG__");
            return;
        }
        wrapper.apply("owner_org_code = {0}", userOrgCode);
    }
}
