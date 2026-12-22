package com.target.ufs.product.dto.request.product;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.Map;

/**
 * 保存前审批检查请求（API_CONTRACT v1.0.3 #21）。
 *
 * <p>对应接口：{@code POST /products/{id}/check-approval}。</p>
 */
@Data
public class CheckApprovalReq {

    /** 待变更字段 key 列表（必填，>=1） */
    @NotEmpty(message = "fields 不能为空")
    private java.util.List<String> fields;

    /**
     * 可选：字段新值（key = 字段名）。
     * <p>契约最小实现只要求 {@code fields}；本字段用于支持"幅度触发"审批（如利率变动 > 20bp，
     * PRODUCT_BACKEND v2.0.1 §11.5）。未传时跳幅度判定，仅按字段级 {@code requiresApproval} 判定。</p>
     */
    private Map<String, String> newValues;
}
