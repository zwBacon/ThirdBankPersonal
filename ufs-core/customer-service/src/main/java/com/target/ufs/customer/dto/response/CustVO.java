package com.target.ufs.customer.dto.response;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class CustVO {
    private Long custId;
    private Integer custType;
    private Integer idType;
    private String idNo;          // 此处可做脱敏（如 110***********1234）
    private String custName;
    private String countryCode;
    private String regionCode;
    private String mobile;        // 脱敏如 138****1234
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
    private Integer version;
    private String createBy;
    private String updateBy;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}