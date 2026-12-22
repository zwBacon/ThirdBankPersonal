package com.target.ufs.product.dto.v2.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

import java.util.List;

/**
 * GET /v2/product-lifecycles/{productId}/events 响应（契约 §2.13）。
 */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class LifecycleEventsResp {

    private List<Event> events;
    private boolean hasMore;

    @Data
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Event {
        private String eventId;
        private String eventType;
        private String eventLabel;
        private String occurredAt;
        private Operator operator;
        private String targetType;
        private String targetId;
        private String summary;
        private Object detail;
        private String source;
    }

    @Data
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Operator {
        private String id;
        private String name;
        private String dept;
    }
}
