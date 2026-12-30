package com.target.ydbank.product.dto;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 渠道发布/下线请求：指定本次操作的渠道编码清单。
 */
@Data
public class ChannelPublishDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 渠道编码清单 */
    @NotEmpty(message = "渠道编码清单不能为空")
    private List<String> channelCodes;
}
