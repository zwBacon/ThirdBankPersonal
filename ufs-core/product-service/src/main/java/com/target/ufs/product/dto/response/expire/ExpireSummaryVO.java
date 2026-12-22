package com.target.ufs.product.dto.response.expire;

import lombok.Data;

/** 文档 3.15.2 到期预警汇总 */
@Data
public class ExpireSummaryVO {
    private String d7Count;
    private String d15Count;
    private String d30Count;
    private String totalAmount;
    private String totalCustomers;
    private String urgentCount;
}