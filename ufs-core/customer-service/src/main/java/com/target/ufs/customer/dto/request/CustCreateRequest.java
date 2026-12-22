package com.target.ufs.customer.dto.request;

import com.target.ufs.customer.common.CustomerConstants;
import com.target.ufs.customer.common.CustomerValidationMessages;
import com.target.ufs.customer.common.enums.CustStatusEnum;
import lombok.Data;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

@Data
public class CustCreateRequest {
    @NotNull(message = CustomerValidationMessages.CUST_TYPE_NOT_NULL)
    private Integer custType;

    @NotNull(message = CustomerValidationMessages.ID_TYPE_NOT_NULL)
    private Integer idType;

    @NotBlank(message = CustomerValidationMessages.ID_NO_NOT_BLANK)
    private String idNo;

    @NotBlank(message = CustomerValidationMessages.CUST_NAME_NOT_BLANK)
    private String custName;

    private String countryCode = CustomerConstants.DEFAULT_COUNTRY_CODE;
    private String regionCode;
    private String mobile;
    private String email;
    private String address;
    private Integer status = CustStatusEnum.NORMAL.getCode();
    private Integer riskLevel = CustomerConstants.DEFAULT_RISK_LEVEL;
    private Integer taxResidentStatus = CustomerConstants.DEFAULT_TAX_RESIDENT;
    private String occupationCode;
    private String custSource;
    private String manageOrgId;
    private String manageEmpId;

    @NotNull(message = CustomerValidationMessages.OPEN_TIME_NOT_NULL)
    private LocalDateTime openTime;

    private Integer kycFlag = CustomerConstants.DEFAULT_KYC_FLAG;
    private Integer kycResult;
    private LocalDateTime kycPassTime;
    private Integer ecifSyncFlag = CustomerConstants.DEFAULT_ECIF_SYNC_FLAG;
    private String createBy;
}
