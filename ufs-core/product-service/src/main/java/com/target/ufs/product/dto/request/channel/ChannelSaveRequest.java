package com.target.ufs.product.dto.request.channel;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ChannelSaveRequest {

    @NotBlank(message = "渠道编码不能为空")
    private String channelCode;

    @NotBlank(message = "渠道名称不能为空")
    private String channelName;

    @NotBlank(message = "渠道类型不能为空")
    private String channelType;

    private String channelIcon;
    private String sortOrder;
    private String enabledFlag;
}