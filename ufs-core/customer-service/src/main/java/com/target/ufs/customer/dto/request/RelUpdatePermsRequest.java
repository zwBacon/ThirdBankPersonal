package com.target.ufs.customer.dto.request;

import lombok.Data;

import java.math.BigDecimal;
import java.util.Map;

/**
 * @author zw
 * @version 1.0
 * Create by 2026/7/24 09:34
 */
@Data
public class RelUpdatePermsRequest {

    private Long relId;
    private Map<String, Object> authPerms;

}
