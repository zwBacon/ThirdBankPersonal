package com.target.ufs.product.service.v2.action;

import lombok.Builder;
import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * 22 个动作的统一出参（即 Result.data）。
 */
@Data
@Builder
public class ActionResponse {

    private boolean ok;
    private boolean replayed;
    private Integer version;
    /** ProductStateLite */
    private Object state;
    /** GuardRule.Violation 列表 */
    private List<?> guardErrors;
    /** {instanceId, instanceCode} */
    private Map<String, Object> approvalInstance;
    private String eventId;
}
