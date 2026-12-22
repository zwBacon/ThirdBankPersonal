package com.target.ufs.product.dto.request.reminder;

import lombok.Data;

/**
 * 文档 3.18.6 执行提醒（M3：body 承载 channelCode）
 */
@Data
public class ReminderExecuteRequest {

    private String channelCode;
}