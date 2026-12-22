package com.target.ufs.product.dto.request.reminder;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ReminderSendRequest {

    @NotNull(message = "提醒规则ID不能为空")
    private Long ruleId;

    private String channelCode;
    private String sentCount;
    private String successCount;
    private String sendStatus;
    private String failDetail;
}