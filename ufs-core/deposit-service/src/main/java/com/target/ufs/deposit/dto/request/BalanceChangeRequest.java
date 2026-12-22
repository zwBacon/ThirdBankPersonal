package com.target.ufs.deposit.dto.request;

import com.target.ufs.deposit.common.DepositValidationMessages;
import lombok.Data;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;

@Data
public class BalanceChangeRequest {
    @NotNull(message = DepositValidationMessages.ACCT_ID_NOT_NULL)
    private Long acctId;

    @NotNull(message = DepositValidationMessages.AMOUNT_NOT_NULL)
    @Positive(message = DepositValidationMessages.AMOUNT_MUST_BE_POSITIVE)
    private BigDecimal amount;

    private String txnDesc;  // 交易描述，用于流水关联
}
