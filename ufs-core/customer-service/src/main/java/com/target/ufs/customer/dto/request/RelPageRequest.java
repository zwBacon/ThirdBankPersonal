package com.target.ufs.customer.dto.request;

import com.target.ufs.customer.common.CustomerConstants;
import lombok.Data;

@Data
public class RelPageRequest {
    private Integer pageNum = CustomerConstants.DEFAULT_PAGE_NUM;
    private Integer pageSize = CustomerConstants.DEFAULT_PAGE_SIZE;

    private Long custId;      // 按客户筛选
    private Long acctId;      // 按账户筛选
    private Integer acctRole; // 按角色筛选
    private Integer relStatus; // 按状态筛选
    private Boolean isPrimary; // 是否主账户
}
