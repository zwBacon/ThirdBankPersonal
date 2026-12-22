package com.target.ufs.product.dto.request.feature;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.Map;

/**
 * 4 特性集更新请求（API_CONTRACT v1.0.3 #18，{@code PUT /products/{id}/feature-sets}）。
 *
 * <p><b>契约</b>：</p>
 * <ul>
 *   <li>{@code setCode}：'biz' | 'issuer' | 'compliance' | 'deposit'（必填）</li>
 *   <li>{@code fields}：{@code Map<字段key, 值>}；服务端用 {@code FieldWhitelistFilter} 过滤（P0-1 静默丢弃）</li>
 *   <li>{@code version}：乐观锁（必填，PRODUCT_BACKEND §8.1 12 个 Update Req 之一）</li>
 * </ul>
 */
@Data
public class FeatureSetsUpdateReq {

    /** 'biz' | 'issuer' | 'compliance' | 'deposit' */
    @NotBlank(message = "setCode 不能为空")
    private String setCode;

    /** 字段集合；白名单外字段静默丢弃 */
    @NotNull(message = "fields 不能为空")
    private Map<String, Object> fields;

    /** 乐观锁版本（对应当前 set 的 version） */
    @NotNull(message = "version 不能为空")
    private Integer version;
}
