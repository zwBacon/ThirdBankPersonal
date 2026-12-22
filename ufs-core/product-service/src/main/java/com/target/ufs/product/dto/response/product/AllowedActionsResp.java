package com.target.ufs.product.dto.response.product;

import lombok.Data;

import java.util.List;

/**
 * 状态机可执行动作响应（API_CONTRACT v1.0.3 #22）。
 *
 * <p>对应接口：{@code GET /products/{id}/allowed-actions}。</p>
 * <p>actions 值域：{@code EDIT / DELETE / COPY / SUBMIT / WITHDRAW / REVIEW / ISSUE /
 * ON_SHELF / OFF_SHELF / ACTIVATE / DEACTIVATE / SAVE_AS_TEMPLATE / EXPORT}
 * （见 {@link com.target.ufs.product.common.enums.ActionTypeEnum}）。</p>
 */
@Data
public class AllowedActionsResp {

    private List<String> actions;

    public static AllowedActionsResp of(List<String> actions) {
        AllowedActionsResp r = new AllowedActionsResp();
        r.setActions(actions);
        return r;
    }
}
