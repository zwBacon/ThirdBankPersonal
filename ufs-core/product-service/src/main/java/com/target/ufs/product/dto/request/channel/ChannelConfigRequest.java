package com.target.ufs.product.dto.request.channel;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ChannelConfigRequest {

    @NotBlank(message = "渠道编码不能为空")
    private String channelCode;

    private String recommendSlots;
    private String tagRules;
    private String sortBy;
}