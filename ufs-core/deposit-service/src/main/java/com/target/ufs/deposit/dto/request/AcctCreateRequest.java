package com.target.ufs.deposit.dto.request;

import com.target.ufs.deposit.common.DepositConstants;
import com.target.ufs.deposit.common.DepositValidationMessages;
import com.target.ufs.deposit.enums.AcctClassEnum;
import com.target.ufs.deposit.enums.TransferFlagEnum;
import lombok.Data;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class AcctCreateRequest {
    @NotNull(message = DepositValidationMessages.PROD_ID_NOT_NULL)
    private Long prodId;

    private String currency = DepositConstants.DEFAULT_CURRENCY;

    @NotNull(message = DepositValidationMessages.EXEC_RATE_NOT_NULL)
    @Positive(message = DepositValidationMessages.RATE_MUST_BE_POSITIVE)
    private BigDecimal execRate;

    @NotNull(message = DepositValidationMessages.OPEN_ORG_ID_NOT_NULL)
    private String openOrgId;

    @NotNull(message = DepositValidationMessages.OPEN_TIME_NOT_NULL)
    private LocalDateTime openTime;

    @NotNull(message = DepositValidationMessages.VALUE_DATE_NOT_NULL)
    private LocalDate valueDate;

    private LocalDate matureDate;          // 定期账户必填
    private Integer acctClass = AcctClassEnum.CURRENT.getCode();         // 默认活期
    private Integer transferFlag = TransferFlagEnum.ALLOW_IN_OUT.getCode();
    private Integer pwdFlag = DepositConstants.DEFAULT_PWD_FLAG;

    // 可选：初始存款金额（如需开户同时存款）
    private BigDecimal initialDeposit = BigDecimal.ZERO;
}
