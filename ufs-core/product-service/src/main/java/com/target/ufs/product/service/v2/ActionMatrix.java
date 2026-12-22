package com.target.ufs.product.service.v2;

import com.target.ufs.product.common.enums.GuardCodeEnum;
import com.target.ufs.product.common.enums.ProductActionCodeEnum;
import com.target.ufs.product.entity.param.AurumProductParamVersion;
import com.target.ufs.product.entity.product.AurumProduct;
import com.target.ufs.product.service.v2.guard.GuardContext;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/**
 * 22 个动作的矩阵：阶段前置 + guard 集合 + 权限码。
 *
 * <p>只读接口的 allowedActions 与动作接口共用本矩阵，保证“状态页能点 = 动作能过”。</p>
 */
public final class ActionMatrix {

    private ActionMatrix() {
    }

    /**
     * @param guards 需要依次求值的 guard（含 {@code GUARD_STATE}）
     * @param stage  阶段前置；不满足直接产出 GUARD_STATE
     */
    public record ActionSpec(ProductActionCodeEnum action,
                             Set<GuardCodeEnum> guards,
                             Predicate<GuardContext> stage) {
    }

    private static final Map<ProductActionCodeEnum, ActionSpec> SPECS = Map.ofEntries(
            entry(ProductActionCodeEnum.SUBMIT_RESEARCH_ADMISSION,
                    Set.of(GuardCodeEnum.GUARD_STATE, GuardCodeEnum.GUARD_APPROVAL_PENDING,
                            GuardCodeEnum.GUARD_CATALOG_MAPPING_MISSING, GuardCodeEnum.GUARD_FIELD_RULE),
                    c -> stage(c).equals("RESEARCH_ADMISSION") && !"TERMINATED".equals(stage(c))),
            entry(ProductActionCodeEnum.SUBMIT_PRE_ISSUANCE,
                    Set.of(GuardCodeEnum.GUARD_STATE, GuardCodeEnum.GUARD_APPROVAL_PENDING,
                            GuardCodeEnum.GUARD_PARAM_NOT_LOCKED, GuardCodeEnum.GUARD_FILE_INCOMPLETE,
                            GuardCodeEnum.GUARD_QUOTA_NOT_CONFIGURED),
                    c -> "ISSUANCE_PREP".equals(stage(c))),
            entry(ProductActionCodeEnum.LIST,
                    Set.of(GuardCodeEnum.GUARD_STATE, GuardCodeEnum.GUARD_PARAM_NOT_PUBLISHED,
                            GuardCodeEnum.GUARD_SALES_SUSPENDED, GuardCodeEnum.GUARD_NO_DISPLAYABLE_ISSUE,
                            GuardCodeEnum.GUARD_QUOTA_INSUFFICIENT, GuardCodeEnum.GUARD_CHANNEL_QUOTA_NOT_CONFIGURED,
                            GuardCodeEnum.GUARD_ACTIVE_CHANGE_OR_CORRECTION, GuardCodeEnum.GUARD_EFFECTIVE_DATE),
                    c -> "ISSUED".equals(stage(c))),
            entry(ProductActionCodeEnum.DELIST,
                    Set.of(GuardCodeEnum.GUARD_STATE),
                    c -> "LISTED".equals(listing(c))),
            entry(ProductActionCodeEnum.SUSPEND,
                    Set.of(GuardCodeEnum.GUARD_STATE),
                    c -> "LISTED".equals(listing(c)) && "ON_SALE".equals(sales(c))),
            entry(ProductActionCodeEnum.RESUME,
                    Set.of(GuardCodeEnum.GUARD_STATE),
                    c -> "SUSPENDED".equals(sales(c))),
            entry(ProductActionCodeEnum.PUBLISH_CHANNEL,
                    Set.of(GuardCodeEnum.GUARD_STATE, GuardCodeEnum.GUARD_SALES_SUSPENDED,
                            GuardCodeEnum.GUARD_CHANNEL_QUOTA_NOT_CONFIGURED, GuardCodeEnum.GUARD_EFFECTIVE_DATE),
                    c -> "LISTED".equals(listing(c))),
            entry(ProductActionCodeEnum.INITIATE_CHANGE,
                    Set.of(GuardCodeEnum.GUARD_STATE, GuardCodeEnum.GUARD_ACTIVE_CHANGE_OR_CORRECTION,
                            GuardCodeEnum.GUARD_APPROVAL_PENDING),
                    c -> "UNLISTED".equals(listing(c))),
            entry(ProductActionCodeEnum.INITIATE_CORRECTION,
                    Set.of(GuardCodeEnum.GUARD_STATE, GuardCodeEnum.GUARD_ACTIVE_CHANGE_OR_CORRECTION),
                    c -> "ISSUANCE_PREP".equals(stage(c))),
            entry(ProductActionCodeEnum.ISSUE_ESTABLISH,
                    Set.of(GuardCodeEnum.GUARD_STATE, GuardCodeEnum.GUARD_ISSUE_QUOTA_EXCEED,
                            GuardCodeEnum.GUARD_QUOTA_INSUFFICIENT),
                    c -> c.getRaisingIssueCount() > 0),
            entry(ProductActionCodeEnum.ISSUE_FAIL,
                    Set.of(GuardCodeEnum.GUARD_STATE),
                    c -> c.getRaisingIssueCount() > 0),
            entry(ProductActionCodeEnum.TERMINATE,
                    Set.of(GuardCodeEnum.GUARD_STATE, GuardCodeEnum.GUARD_UNSETTLED_QUOTA),
                    c -> !"TERMINATED".equals(stage(c))),
            entry(ProductActionCodeEnum.COMPLETE_PARAM,
                    Set.of(GuardCodeEnum.GUARD_STATE, GuardCodeEnum.GUARD_FIELD_RULE),
                    c -> paramStatus(c, "CONFIGURING")),
            entry(ProductActionCodeEnum.LOCK_PARAM,
                    Set.of(GuardCodeEnum.GUARD_STATE, GuardCodeEnum.GUARD_FIELD_RULE),
                    c -> paramStatus(c, "COMPLETED")),
            entry(ProductActionCodeEnum.PUBLISH_PARAM,
                    Set.of(GuardCodeEnum.GUARD_STATE, GuardCodeEnum.GUARD_APPROVAL_NOT_APPROVED),
                    c -> paramStatus(c, "LOCKED")),
            entry(ProductActionCodeEnum.ROLLBACK_PARAM,
                    Set.of(GuardCodeEnum.GUARD_STATE),
                    c -> c.getCurrentParamVersion() != null),
            entry(ProductActionCodeEnum.VERIFY_ATTACHMENT,
                    Set.of(GuardCodeEnum.GUARD_STATE),
                    c -> c.getCurrentParamVersion() != null),
            entry(ProductActionCodeEnum.WAIVE_ATTACHMENT,
                    Set.of(GuardCodeEnum.GUARD_STATE, GuardCodeEnum.GUARD_FIELD_RULE),
                    c -> c.getCurrentParamVersion() != null),
            entry(ProductActionCodeEnum.ADJUST_QUOTA,
                    Set.of(GuardCodeEnum.GUARD_STATE),
                    GuardContext::isQuotaControl),
            entry(ProductActionCodeEnum.OCCUPY_QUOTA,
                    Set.of(GuardCodeEnum.GUARD_STATE, GuardCodeEnum.GUARD_QUOTA_NOT_CONFIGURED,
                            GuardCodeEnum.GUARD_QUOTA_INSUFFICIENT),
                    GuardContext::isQuotaConfigured),
            entry(ProductActionCodeEnum.RELEASE_QUOTA,
                    Set.of(GuardCodeEnum.GUARD_STATE),
                    GuardContext::isQuotaConfigured),
            entry(ProductActionCodeEnum.CONFIRM_QUOTA,
                    Set.of(GuardCodeEnum.GUARD_STATE),
                    GuardContext::isQuotaConfigured)
    );

    private static Map.Entry<ProductActionCodeEnum, ActionSpec> entry(ProductActionCodeEnum a,
                                                                      Set<GuardCodeEnum> guards,
                                                                      Predicate<GuardContext> stage) {
        return Map.entry(a, new ActionSpec(a, guards, stage));
    }

    private static String stage(GuardContext c) {
        AurumProduct p = c.getProduct();
        return p == null || p.getLifecycleStage() == null ? "" : p.getLifecycleStage();
    }

    private static String listing(GuardContext c) {
        AurumProduct p = c.getProduct();
        return p == null || p.getGlobalListingStatus() == null ? "" : p.getGlobalListingStatus();
    }

    private static String sales(GuardContext c) {
        AurumProduct p = c.getProduct();
        return p == null || p.getSalesStatus() == null ? "" : p.getSalesStatus();
    }

    private static boolean paramStatus(GuardContext c, String expected) {
        AurumProductParamVersion v = c.getCurrentParamVersion();
        return v != null && expected.equals(v.getParamVersionStatus());
    }

    public static ActionSpec spec(ProductActionCodeEnum action) {
        ActionSpec s = SPECS.get(action);
        if (s == null) {
            throw new IllegalArgumentException("未注册的动作码: " + action);
        }
        return s;
    }

    /** 只读态动作清单（固定 22 个，顺序与契约 §3 一致）。 */
    public static ProductActionCodeEnum[] all() {
        return ProductActionCodeEnum.values();
    }

    /** 暴露给测试：某动作声明的 guard 集合。 */
    public static Set<GuardCodeEnum> guardsOf(ProductActionCodeEnum action) {
        return EnumSet.copyOf(spec(action).guards());
    }
}
