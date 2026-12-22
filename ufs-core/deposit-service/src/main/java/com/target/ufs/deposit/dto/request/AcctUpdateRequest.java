package com.target.ufs.deposit.dto.request;

import com.target.ufs.deposit.common.DepositValidationMessages;
import lombok.Data;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class AcctUpdateRequest {
    @NotNull(message = DepositValidationMessages.ACCT_ID_NOT_NULL)
    private Long acctId;

    private Long prodId;
    private BigDecimal execRate;
    private Integer transferFlag;
    private Integer pwdFlag;
    private LocalDate matureDate;   // 展期或修改到期日
    // 注意：不允许修改 balance、availBalance、freezeAmount、acctStatus（由专用方法操作）
}
