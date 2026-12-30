package com.target.ydbank.product.dto;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 产品销售渠道视图对象。
 */
@Data
public class ProductChannelVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 渠道编码 */
    private String channelCode;

    /** 渠道名称 */
    private String channelName;

    /** 发布状态：UNPUBLISHED-未发布 / PUBLISHED-已发布 / OFFLINE-已下线 */
    private String publishStatus;

    /** 发布时间 */
    private LocalDateTime publishTime;
}
