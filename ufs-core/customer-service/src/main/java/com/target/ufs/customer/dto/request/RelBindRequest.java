package com.target.ufs.customer.dto.request;

import com.target.ufs.customer.common.CustomerValidationMessages;
import lombok.Data;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.Map;

@Data
public class RelBindRequest {
    @NotNull(message = CustomerValidationMessages.CUST_ID_NOT_NULL)
    private Long custId;

    @NotNull(message = CustomerValidationMessages.ACCT_ID_NOT_NULL)
    private Long acctId;

    @NotNull(message = CustomerValidationMessages.ACCT_ROLE_NOT_NULL)
    private Integer acctRole;   // 1-持有人 2-关联人 3-代理人 等

    private Boolean isPrimary = false;
    private Map<String, Object> authPerms;
    private BigDecimal dailyLimit;
}
