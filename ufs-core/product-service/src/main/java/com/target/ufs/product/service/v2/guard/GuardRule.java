package com.target.ufs.product.service.v2.guard;

import com.target.ufs.product.common.enums.GuardCodeEnum;

/**
 * 单个 guard 规则。
 *
 * <p>实现约束：无状态、可单测；命中返回 {@link Violation}，通过返回 {@code null}。</p>
 */
public interface GuardRule {

    GuardCodeEnum code();

    /**
     * @param ctx 动作上下文（只读）
     * @return 违规信息；通过返回 null
     */
    Violation test(GuardContext ctx);

    /** 违规信息（出口转 Result.data.guardErrors[]）。 */
    record Violation(String code, String field, String message) {
        public static Violation of(GuardCodeEnum c, String field) {
            return new Violation(c.getCode(), field, c.getMessage());
        }

        public static Violation of(GuardCodeEnum c, String field, String message) {
            return new Violation(c.getCode(), field, message);
        }
    }
}
