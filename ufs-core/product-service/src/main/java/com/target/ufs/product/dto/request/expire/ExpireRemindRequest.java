package com.target.ufs.product.dto.request.expire;

import lombok.Data;

/** 文档 3.15.7 到期提醒客户 */
@Data
public class ExpireRemindRequest {
    private String channels;
    private String contentTemplate;
}