package com.target.ufs.customer.dto.request;

import com.target.ufs.customer.common.CustomerValidationMessages;
import lombok.Data;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

@Data
public class CustUpdateRequest {
    @NotNull(message = CustomerValidationMessages.CUST_ID_NOT_NULL)
    private Long custId;

    private Integer custType;
    private Integer idType;
    private String idNo;
    private String custName;
    private String countryCode;
    private String regionCode;
    private String mobile;
    private String email;
    private String address;
    private Integer status;
    private Integer riskLevel;
    private Integer taxResidentStatus;
    private String occupationCode;
    private String custSource;
    private String manageOrgId;
    private String manageEmpId;
    private LocalDateTime openTime;
    private Integer kycFlag;
    private Integer kycResult;
    private LocalDateTime kycPassTime;
    private Integer ecifSyncFlag;
    private String updateBy;
}
