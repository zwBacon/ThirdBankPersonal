package com.target.ufs.deposit.dto.response;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class EventVO {
    private Long eventId;
    private Long acctId;
    private Integer eventType;
    private String dcFlag;
    private BigDecimal txnAmt;
    private BigDecimal balBefore;
    private BigDecimal balAfter;
    private LocalDateTime eventTime;
    private String channelSn;
    private LocalDate acctDate;
    private Integer procStatus;
    private Integer reverseFlag;
    private Long origEventId;
    private String oppAcctNo;
    private String oppAcctName;
    private String oppBankCode;
    private String txnSummary;
    private BigDecimal feeAmt;
    private String globalSn;
    private LocalDateTime createTime;
}