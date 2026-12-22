package com.target.ufs.product.common.statemachine;

import com.target.ufs.common.core.exception.BizException;
import com.target.ufs.product.common.context.UserContext;
import com.target.ufs.product.common.enums.ActionTypeEnum;
import com.target.ufs.product.common.enums.ErrorCodeEnum;
import com.target.ufs.product.common.enums.ProductStatusEnum;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 产品状态机（B8）。
 * <p>集中管理产品状态合法流转，避免状态判断散落各 ServiceImpl。</p>
 * <p><b>状态转换图（9 态）：</b></p>
 * <pre>
 *   DRAFT ──→ PENDING_REVIEW ──→ REVIEWED ──→ PENDING_ISSUE ──→ ISSUING ──→ ON_SALE
 *     ↑              │                              │                        │
 *     └── 撤回 ───────┘                              │                        ├──→ SUSPENDED ──┐
 *                                                    │                        │                │
 *                                                    └──→ ARCHIVED            ├──→ OFF_SHELF ←─┘
 *                                                                              │        │
 *                                                                              │        └──→ ON_SALE（重新上架）
 *                                                                              └──→ ARCHIVED
 * </pre>
 * <p>ARCHIVED 为终态，无出边。</p>
 *
 * <p>v2.0.0 变更：</p>
 * <ul>
 *   <li>新增 {@link #getActions(String, UserContext)}（§11.4 状态机驱动按钮）</li>
 *   <li>新增 {@link #canDelete(String)}（§11.7 删除前置校验）</li>
 * </ul>
 */
public final class ProductStatusMachine {

    private ProductStatusMachine() {}

    /** 状态流转表（key = from，value = 允许的 to 集合） */
    private static final Map<String, Set<String>> TRANSITIONS = Map.of(
            ProductStatusEnum.DRAFT.getCode(), Set.of(
                    ProductStatusEnum.PENDING_REVIEW.getCode(),
                    ProductStatusEnum.ARCHIVED.getCode()),
            ProductStatusEnum.PENDING_REVIEW.getCode(), Set.of(
                    ProductStatusEnum.REVIEWED.getCode(),
                    ProductStatusEnum.DRAFT.getCode(),
                    ProductStatusEnum.ARCHIVED.getCode()),
            ProductStatusEnum.REVIEWED.getCode(), Set.of(
                    ProductStatusEnum.PENDING_ISSUE.getCode(),
                    ProductStatusEnum.ARCHIVED.getCode()),
            ProductStatusEnum.PENDING_ISSUE.getCode(), Set.of(
                    ProductStatusEnum.ISSUING.getCode(),
                    ProductStatusEnum.ARCHIVED.getCode()),
            ProductStatusEnum.ISSUING.getCode(), Set.of(
                    ProductStatusEnum.ON_SALE.getCode(),
                    ProductStatusEnum.ARCHIVED.getCode()),
            ProductStatusEnum.ON_SALE.getCode(), Set.of(
                    ProductStatusEnum.SUSPENDED.getCode(),
                    ProductStatusEnum.OFF_SHELF.getCode(),
                    ProductStatusEnum.ARCHIVED.getCode()),
            ProductStatusEnum.SUSPENDED.getCode(), Set.of(
                    ProductStatusEnum.ON_SALE.getCode(),
                    ProductStatusEnum.OFF_SHELF.getCode(),
                    ProductStatusEnum.ARCHIVED.getCode()),
            ProductStatusEnum.OFF_SHELF.getCode(), Set.of(
                    ProductStatusEnum.ON_SALE.getCode(),
                    ProductStatusEnum.ARCHIVED.getCode()),
            ProductStatusEnum.ARCHIVED.getCode(), Collections.emptySet()
    );

    /**
     * 判断是否能从 {@code from} 流转到 {@code to}。
     * <p>from / to 为空 / 非法时返回 {@code false}。</p>
     */
    public static boolean canTransit(String from, String to) {
        if (from == null || to == null) return false;
        if (!ProductStatusEnum.isValid(from) || !ProductStatusEnum.isValid(to)) return false;
        Set<String> allowed = TRANSITIONS.get(from);
        return allowed != null && allowed.contains(to);
    }

    /** 断言能从 {@code from} 流转到 {@code to}；非法时抛 {@link BizException} */
    public static void assertTransit(String from, String to) {
        if (!canTransit(from, to)) {
            throw new BizException(ErrorCodeEnum.PRODUCT_STATUS_TRANSIT_INVALID, from, to);
        }
    }

    /** 是否可编辑（与 {@link ProductStatusEnum#isEditable(String)} 等价） */
    public static boolean isEditable(String code) {
        return ProductStatusEnum.isEditable(code);
    }

    /** 返回某状态的允许目标集合（只读） */
    public static Set<String> allowedTargets(String from) {
        if (from == null) return Collections.emptySet();
        return TRANSITIONS.getOrDefault(from, Collections.emptySet());
    }

    /**
     * v2.0.0 新增：根据当前状态 + 用户权限返回可执行动作。
     * <p>对应 PRODUCT_BACKEND v2.0.1 §11.4。</p>
     * <p>前端<b>不写</b> {@code v-if="status==='DRAFT'"}，改读本方法返回的 actions。</p>
     */
    public static List<String> getActions(String status, UserContext userContext) {
        if (status == null) return Collections.emptyList();

        List<String> actions = new ArrayList<>();
        switch (status) {
            case "DRAFT" -> {
                if (userContext.hasPermission("product:edit"))     actions.add(ActionTypeEnum.EDIT.getCode());
                if (userContext.hasPermission("product:delete"))   actions.add(ActionTypeEnum.DELETE.getCode());
                if (userContext.hasPermission("product:copy"))     actions.add(ActionTypeEnum.COPY.getCode());
                if (userContext.hasPermission("product:submit"))   actions.add(ActionTypeEnum.SUBMIT.getCode());
                if (userContext.hasPermission("product:template")) actions.add(ActionTypeEnum.SAVE_AS_TEMPLATE.getCode());
            }
            case "PENDING_REVIEW" -> {
                if (userContext.hasPermission("product:review"))   actions.add(ActionTypeEnum.REVIEW.getCode());
                if (userContext.hasPermission("product:withdraw")) actions.add(ActionTypeEnum.WITHDRAW.getCode());
            }
            case "REVIEWED" -> {
                if (userContext.hasPermission("product:issue"))    actions.add(ActionTypeEnum.ISSUE.getCode());
                if (userContext.hasPermission("product:copy"))     actions.add(ActionTypeEnum.COPY.getCode());
            }
            case "PENDING_ISSUE" -> {
                if (userContext.hasPermission("product:issue"))    actions.add(ActionTypeEnum.ISSUE.getCode());
            }
            case "ISSUING" -> {
                if (userContext.hasPermission("product:shelf"))    actions.add(ActionTypeEnum.ON_SHELF.getCode());
            }
            case "ON_SALE" -> {
                if (userContext.hasPermission("product:shelf"))    actions.add(ActionTypeEnum.OFF_SHELF.getCode());
                if (userContext.hasPermission("product:edit"))     actions.add(ActionTypeEnum.EDIT.getCode());
            }
            case "SUSPENDED" -> {
                if (userContext.hasPermission("product:shelf")) {
                    actions.add(ActionTypeEnum.ON_SHELF.getCode());
                    actions.add(ActionTypeEnum.OFF_SHELF.getCode());
                }
            }
            case "OFF_SHELF" -> {
                if (userContext.hasPermission("product:shelf"))    actions.add(ActionTypeEnum.ON_SHELF.getCode());
                if (userContext.hasPermission("product:edit"))     actions.add(ActionTypeEnum.EDIT.getCode());
            }
            case "ARCHIVED" -> {
                // 终态，无可执行动作
            }
            default -> throw new BizException(ErrorCodeEnum.PRODUCT_STATUS_TRANSIT_INVALID, status, status);
        }
        actions.add(ActionTypeEnum.EXPORT.getCode());  // 所有状态均可导出
        return actions;
    }

    /**
     * v2.0.0 新增：判断当前状态是否允许删除。
     * <p>仅 DRAFT / ARCHIVED 允许删除（BACKEND_QUESTIONS P0-8 裁决）。</p>
     */
    public static boolean canDelete(String status) {
        return ProductStatusEnum.DRAFT.getCode().equals(status)
                || ProductStatusEnum.ARCHIVED.getCode().equals(status);
    }
}
