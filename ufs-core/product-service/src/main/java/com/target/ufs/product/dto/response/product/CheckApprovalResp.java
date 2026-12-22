package com.target.ufs.product.dto.response.product;

import lombok.Data;

import java.util.List;

/**
 * 保存前审批检查响应（API_CONTRACT v1.0.3 #21 / §5 CheckApprovalResp）。
 */
@Data
public class CheckApprovalResp {

    /** 是否需要审批 */
    private Boolean required;

    /** 推荐审批流编码（required=true 时返回；供前端默认选中） */
    private String flowCode;

    /** 触发原因（如"利率变更幅度 > 20bp"） */
    private List<String> reasons;

    public static CheckApprovalResp of(boolean required, String flowCode, List<String> reasons) {
        CheckApprovalResp r = new CheckApprovalResp();
        r.setRequired(required);
        r.setFlowCode(flowCode);
        r.setReasons(reasons);
        return r;
    }
}
