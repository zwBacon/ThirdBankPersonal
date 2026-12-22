package com.target.ufs.deposit.dto.response;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class AcctVO {
    private Long acctId;
    private Long prodId;
    private String currency;
    private BigDecimal balance;
    private BigDecimal availBalance;
    private BigDecimal freezeAmount;
    private Integer acctStatus;
    private BigDecimal execRate;
    private String openOrgId;
    private LocalDateTime openTime;
    private LocalDate valueDate;
    private LocalDate matureDate;
    private Integer acctClass;
    private Integer transferFlag;
    private LocalDate lastIntDate;
    private LocalDate nextIntDate;
    private BigDecimal accruedInt;
    private Integer pwdFlag;
    private Integer version;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}