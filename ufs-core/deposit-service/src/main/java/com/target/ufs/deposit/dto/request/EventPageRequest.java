package com.target.ufs.deposit.dto.request;

import com.target.ufs.deposit.common.DepositConstants;
import lombok.Data;
import java.time.LocalDate;

@Data
public class EventPageRequest {
    private Integer pageNum = DepositConstants.DEFAULT_PAGE_NUM;
    private Integer pageSize = DepositConstants.DEFAULT_PAGE_SIZE;

    private Long acctId;          // 按账户筛选
    private Integer eventType;    // 按事件类型
    private Integer procStatus;   // 按处理状态
    private LocalDate startDate;  // 会计日期开始
    private LocalDate endDate;    // 会计日期结束
    private String globalSn;      // 全局流水号（精确查询）
    private String channelSn;     // 渠道流水号（精确查询）
}
