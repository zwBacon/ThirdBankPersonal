package com.target.ydbank.product.support;

import com.target.ydbank.iam.core.BizException;
import com.target.ydbank.iam.core.ErrorCode;
import com.target.ydbank.product.enums.ProductStatus;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * 产品状态机，依据《附录 B.1》产品状态。
 * <p>
 * 分支：申报拒绝 → 草稿；发行拒绝 → 发行补充中；无可用审批模板 → 待审批（台账可手动提交）；
 * 已上架发起变更 → 变更审批中 → 变更生效（回到已上架）。状态流转一律配合条件更新使用（R-034）。
 */
public final class ProductStateMachine {

    private static final Map<ProductStatus, Set<ProductStatus>> TRANSITIONS =
            new EnumMap<>(ProductStatus.class);

    static {
        TRANSITIONS.put(ProductStatus.DRAFT, EnumSet.of(ProductStatus.DECLARE_PENDING));
        TRANSITIONS.put(ProductStatus.DECLARE_PENDING,
                EnumSet.of(ProductStatus.DRAFT, ProductStatus.DECLARE_APPROVED, ProductStatus.PENDING_APPROVAL));
        TRANSITIONS.put(ProductStatus.PENDING_APPROVAL,
                EnumSet.of(ProductStatus.DECLARE_PENDING, ProductStatus.ISSUE_PENDING));
        TRANSITIONS.put(ProductStatus.DECLARE_APPROVED, EnumSet.of(ProductStatus.ISSUE_FILLING));
        TRANSITIONS.put(ProductStatus.ISSUE_FILLING,
                EnumSet.of(ProductStatus.ISSUE_PENDING, ProductStatus.PENDING_APPROVAL));
        TRANSITIONS.put(ProductStatus.ISSUE_PENDING,
                EnumSet.of(ProductStatus.ISSUE_FILLING, ProductStatus.ISSUE_APPROVED));
        TRANSITIONS.put(ProductStatus.ISSUE_APPROVED, EnumSet.of(ProductStatus.ON_SHELF));
        TRANSITIONS.put(ProductStatus.ON_SHELF,
                EnumSet.of(ProductStatus.OFF_SHELF, ProductStatus.EXPIRED, ProductStatus.CHANGING));
        TRANSITIONS.put(ProductStatus.OFF_SHELF, EnumSet.of(ProductStatus.ON_SHELF, ProductStatus.EXPIRED));
        TRANSITIONS.put(ProductStatus.CHANGING, EnumSet.of(ProductStatus.ON_SHELF));
        TRANSITIONS.put(ProductStatus.EXPIRED, EnumSet.noneOf(ProductStatus.class));
    }

    private ProductStateMachine() {
    }

    /**
     * 判断状态流转是否在附录 B.1 允许范围内。
     */
    public static boolean canTransition(ProductStatus from, ProductStatus to) {
        if (from == null || to == null || from == to) {
            return false;
        }
        return TRANSITIONS.getOrDefault(from, Set.of()).contains(to);
    }

    /**
     * 校验状态流转，不允许即返回状态冲突（409）。
     */
    public static void assertTransition(ProductStatus from, ProductStatus to) {
        if (!canTransition(from, to)) {
            throw new BizException(ErrorCode.PRODUCT_STATE_CONFLICT);
        }
    }
}
