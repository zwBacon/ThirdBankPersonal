package com.target.ufs.product.dto.request.reminder;

import lombok.Data;

/**
 * 文档 3.18.5 测试发送提醒（M3：body 承载 channelCode + testMobile）
 */
@Data
public class ReminderTestSendRequest {

    private String channelCode;

    /** 测试手机号（原 Controller 用 Query 参数 testTarget，字段名与 v2.1 对齐为 testMobile） */
    private String testMobile;
}