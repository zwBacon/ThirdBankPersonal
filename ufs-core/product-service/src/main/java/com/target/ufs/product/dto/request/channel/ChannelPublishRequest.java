package com.target.ufs.product.dto.request.channel;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ChannelPublishRequest {

    @NotNull(message = "产品ID不能为空")
    private Long productId;

    @NotBlank(message = "渠道编码不能为空")
    private String channelCode;

    private String publishFlag;
    private String displayTag;
    private String pinnedFlag;
}