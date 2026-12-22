package com.target.ufs.product.dto.response.channel;

import lombok.Data;
import java.util.List;

/** 文档 3.11.8 渠道发布总览 */
@Data
public class ChannelOverviewVO {
    private String totalCells;
    private String totalOn;
    private String overallRatio;
    private List<ChannelStat> channelStats;

    @Data
    public static class ChannelStat {
        private String channelCode;
        private String channelName;
        private String onCount;
        private String total;
        private String ratio;
    }
}