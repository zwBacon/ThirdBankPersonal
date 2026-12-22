package com.target.ufs.product.dto.request.channel;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ChannelWhitelistRequest {

    @NotBlank(message = "渠道编码不能为空")
    private String channelCode;

    private String allowedFlag;
    private String requireVipFlag;
    private String regionLimit;
}