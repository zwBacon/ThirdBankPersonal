package com.target.ufs.product.dto.response.product;

import lombok.Data;

/**
 * 产品编码生成 / 预占响应（API_CONTRACT v1.0.3 #24）。
 *
 * <p><b>语义</b>：</p>
 * <ul>
 *   <li>{@code reserved=true}：前端拿到后<b>必须</b>回传给 {@code POST /products}；
 *       后端校验 Redis 一致性，否则 {@code P01002}（PRODUCT_BACKEND §6.6）</li>
 *   <li>{@code reserved=false}：纯预览，提交时前端仍携带该 code，后端重新校验唯一性</li>
 *   <li>{@code expireAt}：{@code reserved=true} 时返回（Redis TTL 到期时间，23 位字符串）</li>
 * </ul>
 */
@Data
public class NextCodeResp {

    /** 生成 / 预占的产品编码 */
    private String code;

    /** true=预占（写入 Redis）；false=纯预览 */
    private Boolean reserved;

    /** 预占到期时间（reserved=true 时返回，23 位字符串） */
    private String expireAt;

    /** 编码预占时间 */
    private String aliveTimes;

    public static NextCodeResp of(String code, boolean reserved, String expireAt, String aliveTimes) {
        NextCodeResp r = new NextCodeResp();
        r.setCode(code);
        r.setReserved(reserved);
        r.setExpireAt(expireAt);
        r.setAliveTimes(aliveTimes);
        return r;
    }
}
