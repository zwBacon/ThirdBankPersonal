package com.target.ufs.product.dto.response.channel;

import lombok.Data;
import java.util.List;
import java.util.Map;

/** 文档 3.11.7 渠道发布矩阵 */
@Data
public class ChannelMatrixVO {
    private List<Channel> channels;
    private List<Row> rows;

    @Data
    public static class Channel {
        private String channelCode;
        private String channelName;
        private String channelType;
    }

    @Data
    public static class Row {
        private String productId;
        private String productCode;
        private String productName;
        /** key=channelCode, value=Cell */
        private Map<String, Cell> cells;
    }

    @Data
    public static class Cell {
        private String publishFlag;
        private String displayTag;
        private String pinnedFlag;
    }
}