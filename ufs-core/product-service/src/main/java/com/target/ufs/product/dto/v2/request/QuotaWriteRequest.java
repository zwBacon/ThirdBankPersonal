package com.target.ufs.product.dto.v2.request;

import lombok.Data;

import java.util.List;

/**
 * PUT /v2/products/{id}/quota 与 /quota/channels 请求体（契约 §2.8）。
 */
@Data
public class QuotaWriteRequest {

    /** 产品总额度（元，2 位小数） */
    private String totalAmount;
    private String warnThreshold;
    /** TRUE / FALSE */
    private String quotaControl;
    /** channels 接口专用 */
    private List<Channel> channels;

    @Data
    public static class Channel {
        private String channelCode;
        private String allocAmount;
    }
}
