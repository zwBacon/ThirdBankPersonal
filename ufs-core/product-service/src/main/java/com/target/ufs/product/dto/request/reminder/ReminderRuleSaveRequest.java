package com.target.ufs.product.dto.request.reminder;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ReminderRuleSaveRequest {

    @NotBlank(message = "规则名称不能为空")
    private String ruleName;

    private String productScope;
    private String daysBefore;
    private String targetType;
    private String channels;
    private String freqType;
    private String contentTemplate;
    private String enabledFlag;
}