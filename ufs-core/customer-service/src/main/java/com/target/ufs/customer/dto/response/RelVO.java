package com.target.ufs.customer.dto.response;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

@Data
public class RelVO {
    private Long relId;
    private Long custId;
    private Long acctId;
    private Integer acctRole;
    private Boolean isPrimary;
    private LocalDateTime bindTime;
    private Integer relStatus;
    private LocalDateTime unbindTime;
    private Map<String, Object> authPerms;
    private BigDecimal dailyLimit;
    private Integer version;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}