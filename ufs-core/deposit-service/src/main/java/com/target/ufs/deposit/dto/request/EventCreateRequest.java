package com.target.ufs.deposit.dto.request;

import com.target.ufs.deposit.common.DepositConstants;
import com.target.ufs.deposit.common.DepositValidationMessages;
import com.target.ufs.deposit.enums.ProcStatusEnum;
import lombok.Data;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class EventCreateRequest {
    @NotNull(message = DepositValidationMessages.ACCT_ID_NOT_NULL)
    private Long acctId;

    @NotNull(message = DepositValidationMessages.EVENT_TYPE_NOT_NULL)
    private Integer eventType;

    @NotBlank(message = DepositValidationMessages.DC_FLAG_NOT_BLANK)
    private String dcFlag;  // D / C

    @NotNull(message = DepositValidationMessages.TXN_AMT_NOT_NULL)
    private BigDecimal txnAmt;

    @NotNull(message = DepositValidationMessages.BAL_BEFORE_NOT_NULL)
    private BigDecimal balBefore;

    @NotNull(message = DepositValidationMessages.BAL_AFTER_NOT_NULL)
    private BigDecimal balAfter;

    private LocalDateTime eventTime = LocalDateTime.now();

    @NotBlank(message = DepositValidationMessages.CHANNEL_SN_NOT_BLANK)
    private String channelSn;

    @NotNull(message = DepositValidationMessages.ACCT_DATE_NOT_NULL)
    private LocalDate acctDate;

    private Integer procStatus = ProcStatusEnum.PENDING.getCode();
    private Integer reverseFlag = DepositConstants.REVERSE_FLAG_NORMAL;
    private Long origEventId;
    private String oppAcctNo;
    private String oppAcctName;
    private String oppBankCode;
    private String txnSummary;
    private BigDecimal feeAmt = BigDecimal.ZERO;

    @NotBlank(message = DepositValidationMessages.GLOBAL_SN_NOT_BLANK)
    private String globalSn;
}
