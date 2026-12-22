package com.target.ufs.product.dto.response.channel;

import lombok.Data;

/**
 * 产品渠道发布统计（v2.3.0 新增，{@code GET /channels/statistics?productIds=...}）。
 *
 * <p><b>用途</b>：渠道管理主从布局左侧列表，展示每个产品的发布进度（如 38/50）。</p>
 *
 * <p><b>口径</b>：</p>
 * <ul>
 *   <li>{@code total} = {@code aurum_channel.enabled_flag='TRUE'} 的渠道数（全机构共用同一口径）</li>
 *   <li>{@code published} = 该产品在 {@code aurum_product_channel_publish.publish_flag='TRUE'} 的记录数</li>
 * </ul>
 */
@Data
public class ChannelStatisticsVO {

    /** 产品 ID */
    private String productId;

    /** 已发布渠道数 */
    private Long published;

    /** 启用的总渠道数 */
    private Long total;
}
