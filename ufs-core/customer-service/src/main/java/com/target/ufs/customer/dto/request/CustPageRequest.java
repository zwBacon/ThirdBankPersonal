package com.target.ufs.customer.dto.request;

import com.target.ufs.customer.common.CustomerConstants;
import lombok.Data;

@Data
public class CustPageRequest {
    private Integer pageNum = CustomerConstants.DEFAULT_PAGE_NUM;
    private Integer pageSize = CustomerConstants.DEFAULT_PAGE_SIZE;

    private String keyword;          // 模糊搜索：姓名/证件号/手机号
    private Integer idType;          // 精确证件类型
    private String idNo;             // 精确证件号
    private Integer status;          // 状态筛选
    private Integer riskLevel;       // 风险等级
    private String manageOrgId;      // 管理机构
    private Integer custType;        // 客户类型
}
