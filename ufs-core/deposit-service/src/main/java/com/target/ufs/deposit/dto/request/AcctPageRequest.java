package com.target.ufs.deposit.dto.request;

import com.target.ufs.deposit.common.DepositConstants;
import lombok.Data;
import java.time.LocalDateTime;

@Data
public class AcctPageRequest {
    private Integer pageNum = DepositConstants.DEFAULT_PAGE_NUM;
    private Integer pageSize = DepositConstants.DEFAULT_PAGE_SIZE;

    private Long acctId;
    private Long prodId;
    private Integer acctStatus;
    private String openOrgId;
    private LocalDateTime startDate;  // 开户时间范围
    private LocalDateTime endDate;
}
