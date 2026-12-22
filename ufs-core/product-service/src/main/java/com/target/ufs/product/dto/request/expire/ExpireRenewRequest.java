package com.target.ufs.product.dto.request.expire;

import lombok.Data;

/** 文档 3.15.8 到期发起续作 */
@Data
public class ExpireRenewRequest {
    /** MANUAL / AUTO */
    private String renewType;
    private String renewAmount;
    private String renewRate;
}