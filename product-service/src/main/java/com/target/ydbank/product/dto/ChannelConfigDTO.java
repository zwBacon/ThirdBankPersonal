package com.target.ydbank.product.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.io.Serializable;

/**
 * 渠道配置请求：新增或更新产品销售渠道（渠道发布前置配置）。
 */
@Data
public class ChannelConfigDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 渠道编码 */
    @NotBlank(message = "渠道编码不能为空")
    private String channelCode;

    /** 渠道名称 */
    private String channelName;

    /** 备注 */
    private String remark;
}
