package com.target.ufs.product.common.statemachine;

import com.target.ufs.common.core.exception.BizException;
import com.target.ufs.product.common.enums.ActionTypeEnum;
import com.target.ufs.product.common.enums.ApprovalStatusEnum;
import com.target.ufs.product.common.enums.ChannelStatusEnum;
import com.target.ufs.product.common.enums.ErrorCodeEnum;
import com.target.ufs.product.common.enums.LifecycleStageEnum;

import java.util.ArrayList;
import java.util.List;

/**
 * 产品三维状态机（唯一实现，BACKEND_V2 §5.2）。
 *
 * <p><b>v2.5.0 变更</b>：</p>
 * <ul>
 *   <li>研发准入相关事件（SUBMIT_RESEARCH / APPROVE_RESEARCH / REJECT_RESEARCH）
 *       同时兼容旧值 {@code RESEARCH_PENDING} 与新值 {@code RESEARCH_ADMISSION}</li>
 *   <li>SUBMIT_RESEARCH 的审批前置从 {@code PENDING / REJECTED} 扩展为
 *       {@code DRAFT / PENDING / REJECTED}，与新建页「保存草稿 → 提交审批」两步走一致</li>
 *   <li>输出统一为生命周期 {@code RESEARCH_ADMISSION}</li>
 *   <li>allowedActions 同时识别 {@code RESEARCH_PENDING} 与 {@code RESEARCH_ADMISSION}</li>
 * </ul>
 */
public final class ProductThreeStateMachine {

    private ProductThreeStateMachine() {}

    public enum Event {
        CREATE,
        SUBMIT_RESEARCH,
        APPROVE_RESEARCH,
        REJECT_RESEARCH,
        SUBMIT_ISSUE,
        APPROVE_ISSUE,
        REJECT_ISSUE,
        ON_SHELF,
        OFF_SHELF,
        CHANGE_REPUBLISH,
        TERMINATE
    }

    public record State(String lifecycleStage, String approvalStatus, String channelStatus) {
    }

    public static State next(Event event, String lifecycle, String approval, String channel) {
        String lc = lifecycle;
        String ap = approval;
        String ch = channel;
        State current = new State(lc, ap, ch);

        return switch (event) {
            case CREATE -> new State(code(LifecycleStageEnum.RESEARCH_ADMISSION),
                    code(ApprovalStatusEnum.DRAFT), code(ChannelStatusEnum.NOT_LISTED));

            case SUBMIT_RESEARCH -> {
                // ✅ 兼容新旧生命周期 + 允许 DRAFT 首次提交
                requireAnyLc(lc, LifecycleStageEnum.RESEARCH_PENDING, LifecycleStageEnum.RESEARCH_ADMISSION);
                requireAnyAp3(ap, ApprovalStatusEnum.DRAFT, ApprovalStatusEnum.PENDING, ApprovalStatusEnum.REJECTED);
                yield new State(code(LifecycleStageEnum.RESEARCH_ADMISSION),
                        code(ApprovalStatusEnum.PENDING), code(ChannelStatusEnum.NOT_LISTED));
            }

            case APPROVE_RESEARCH -> {
                requireAnyLc(lc, LifecycleStageEnum.RESEARCH_PENDING, LifecycleStageEnum.RESEARCH_ADMISSION);
                requireAp(ap, ApprovalStatusEnum.PENDING);
                yield new State(code(LifecycleStageEnum.ISSUE_PREPARING),
                        code(ApprovalStatusEnum.APPROVED), code(ChannelStatusEnum.NOT_LISTED));
            }

            case REJECT_RESEARCH -> {
                requireAnyLc(lc, LifecycleStageEnum.RESEARCH_PENDING, LifecycleStageEnum.RESEARCH_ADMISSION);
                requireAp(ap, ApprovalStatusEnum.PENDING);
                yield new State(code(LifecycleStageEnum.RESEARCH_ADMISSION),
                        code(ApprovalStatusEnum.REJECTED), code(ChannelStatusEnum.NOT_LISTED));
            }

            case SUBMIT_ISSUE -> {
                require(lc, LifecycleStageEnum.ISSUE_PREPARING);
                requireAny(ap, ApprovalStatusEnum.APPROVED, ApprovalStatusEnum.REJECTED);
                yield new State(lc, code(ApprovalStatusEnum.PENDING), code(ChannelStatusEnum.NOT_LISTED));
            }

            case APPROVE_ISSUE -> {
                require(lc, LifecycleStageEnum.ISSUE_PREPARING);
                requireAp(ap, ApprovalStatusEnum.PENDING);
                yield new State(code(LifecycleStageEnum.ON_SALE),
                        code(ApprovalStatusEnum.APPROVED), code(ChannelStatusEnum.NOT_LISTED));
            }

            case REJECT_ISSUE -> {
                require(lc, LifecycleStageEnum.ISSUE_PREPARING);
                requireAp(ap, ApprovalStatusEnum.PENDING);
                yield new State(code(LifecycleStageEnum.ISSUE_PREPARING),
                        code(ApprovalStatusEnum.REJECTED), code(ChannelStatusEnum.NOT_LISTED));
            }

            case ON_SHELF -> {
                require(lc, LifecycleStageEnum.ON_SALE);
                requireAp(ap, ApprovalStatusEnum.APPROVED);
                requireAnyCh(ch, ChannelStatusEnum.NOT_LISTED, ChannelStatusEnum.UNLISTED);
                yield new State(lc, ap, code(ChannelStatusEnum.LISTED));
            }

            case OFF_SHELF -> {
                requireAny(lc, LifecycleStageEnum.ON_SALE, LifecycleStageEnum.IN_FORCE);
                requireCh(ch, ChannelStatusEnum.LISTED);
                yield new State(code(LifecycleStageEnum.IN_FORCE), code(ApprovalStatusEnum.APPROVED),
                        code(ChannelStatusEnum.UNLISTED));
            }

            case CHANGE_REPUBLISH -> {
                require(lc, LifecycleStageEnum.IN_FORCE);
                requireCh(ch, ChannelStatusEnum.UNLISTED);
                yield new State(code(LifecycleStageEnum.ON_SALE),
                        code(ApprovalStatusEnum.APPROVED), code(ChannelStatusEnum.LISTED));
            }

            case TERMINATE -> {
                requireAny(lc, LifecycleStageEnum.ON_SALE, LifecycleStageEnum.IN_FORCE);
                if (code(ApprovalStatusEnum.PENDING).equals(ap)) {
                    throw notAllowed(current, "审批中禁止终止");
                }
                yield new State(code(LifecycleStageEnum.TERMINATED),
                        code(ApprovalStatusEnum.APPROVED), code(ChannelStatusEnum.UNLISTED));
            }
        };
    }

    public static List<String> allowedActions(String lifecycle, String approval, String channel) {
        List<String> actions = new ArrayList<>();
        if (lifecycle == null || approval == null) {
            return actions;
        }
        boolean pending = code(ApprovalStatusEnum.PENDING).equals(approval);
        boolean approved = code(ApprovalStatusEnum.APPROVED).equals(approval);

        if (LifecycleStageEnum.TERMINATED.getCode().equals(lifecycle)) {
            actions.add(ActionTypeEnum.EXPORT.getCode());
            return actions;
        }
        if (pending) {
            actions.add(ActionTypeEnum.EXPORT.getCode());
            return actions;
        }

        LifecycleStageEnum stage = LifecycleStageEnum.of(lifecycle);
        if (stage == null) return actions;
        switch (stage) {
            // ✅ 兼容新旧生命周期；DRAFT / REJECTED 均可编辑 / 提交 / 删除
            case RESEARCH_PENDING, RESEARCH_ADMISSION -> {
                if (code(ApprovalStatusEnum.DRAFT).equals(approval)
                        || code(ApprovalStatusEnum.REJECTED).equals(approval)) {
                    actions.add(ActionTypeEnum.EDIT.getCode());
                    actions.add(ActionTypeEnum.SUBMIT.getCode());
                    actions.add(ActionTypeEnum.DELETE.getCode());
                }
            }
            case ISSUE_PREPARING -> {
                if (approved || code(ApprovalStatusEnum.REJECTED).equals(approval)) {
                    actions.add(ActionTypeEnum.EDIT.getCode());
                    actions.add(ActionTypeEnum.SUBMIT.getCode());
                    actions.add(ActionTypeEnum.DELETE.getCode());
                }
            }
            case ON_SALE -> {
                if (approved) {
                    actions.add(ActionTypeEnum.EDIT.getCode());
                    if (code(ChannelStatusEnum.LISTED).equals(channel)) {
                        actions.add(ActionTypeEnum.OFF_SHELF.getCode());
                    } else {
                        actions.add(ActionTypeEnum.ON_SHELF.getCode());
                    }
                }
            }
            case IN_FORCE -> {
                if (approved) {
                    actions.add(ActionTypeEnum.EDIT.getCode());
                    if (code(ChannelStatusEnum.LISTED).equals(channel)) {
                        actions.add(ActionTypeEnum.OFF_SHELF.getCode());
                    } else {
                        actions.add(ActionTypeEnum.ON_SHELF.getCode());
                    }
                    actions.add(ActionTypeEnum.TERMINATE.getCode());
                }
            }
            default -> {
            }
        }
        actions.add(ActionTypeEnum.EXPORT.getCode());
        return actions;
    }

    public static void assertNotPending(String approvalStatus) {
        if (code(ApprovalStatusEnum.PENDING).equals(approvalStatus)) {
            throw new BizException(ErrorCodeEnum.PRODUCT_APPROVAL_LOCKED);
        }
    }

    public static boolean isPending(String approvalStatus) {
        return code(ApprovalStatusEnum.PENDING).equals(approvalStatus);
    }

    private static String code(LifecycleStageEnum e) {
        return e.getCode();
    }

    private static String code(ApprovalStatusEnum e) {
        return e.getCode();
    }

    private static String code(ChannelStatusEnum e) {
        return e.getCode();
    }

    private static void require(String actual, LifecycleStageEnum expected) {
        if (!expected.getCode().equals(actual)) {
            throw notAllowed(new State(actual, null, null),
                    "要求生命周期=" + expected.getCode());
        }
    }

    private static void requireAny(String actual, LifecycleStageEnum... expected) {
        for (LifecycleStageEnum e : expected) {
            if (e.getCode().equals(actual)) return;
        }
        throw notAllowed(new State(actual, null, null), "生命周期前置条件不满足");
    }

    /** ✅ 新增：允许两个生命周期值（RESEARCH_PENDING / RESEARCH_ADMISSION 兼容） */
    private static void requireAnyLc(String actual, LifecycleStageEnum a, LifecycleStageEnum b) {
        if (a.getCode().equals(actual) || b.getCode().equals(actual)) return;
        throw notAllowed(new State(actual, null, null),
                "生命周期前置条件不满足（要求 " + a.getCode() + " 或 " + b.getCode() + "）");
    }

    private static void requireAp(String actual, ApprovalStatusEnum expected) {
        if (!expected.getCode().equals(actual)) {
            throw notAllowed(new State(null, actual, null),
                    "要求审批状态=" + expected.getCode());
        }
    }

    private static void requireAny(String actual, ApprovalStatusEnum a, ApprovalStatusEnum b) {
        if (a.getCode().equals(actual) || b.getCode().equals(actual)) return;
        throw notAllowed(new State(null, actual, null), "审批状态前置条件不满足");
    }

    /** ✅ 新增：允许三个审批状态（DRAFT / PENDING / REJECTED） */
    private static void requireAnyAp3(String actual, ApprovalStatusEnum a,
                                       ApprovalStatusEnum b, ApprovalStatusEnum c) {
        if (a.getCode().equals(actual) || b.getCode().equals(actual) || c.getCode().equals(actual)) return;
        throw notAllowed(new State(null, actual, null), "审批状态前置条件不满足");
    }

    private static void requireAnyCh(String actual, ChannelStatusEnum a, ChannelStatusEnum b) {
        if (a.getCode().equals(actual) || b.getCode().equals(actual)) return;
        throw notAllowed(new State(null, null, actual), "渠道状态前置条件不满足");
    }

    private static void requireCh(String actual, ChannelStatusEnum expected) {
        if (!expected.getCode().equals(actual)) {
            throw notAllowed(new State(null, null, actual),
                    "要求渠道状态=" + expected.getCode());
        }
    }

    private static BizException notAllowed(State state, String detail) {
        String msg = "当前状态[阶段=" + state.lifecycleStage()
                + ", 审批=" + state.approvalStatus()
                + ", 渠道=" + state.channelStatus() + "] " + detail;
        return new BizException(ErrorCodeEnum.PRODUCT_ACTION_NOT_ALLOWED, msg);
    }
}
