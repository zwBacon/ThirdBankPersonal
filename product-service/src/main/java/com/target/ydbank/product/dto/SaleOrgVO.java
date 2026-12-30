package com.target.ydbank.product.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 可售机构视图。
 */
@Data
public class SaleOrgVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 机构编码 */
    private String orgCode;

    /** 机构名称 */
    private String orgName;

    /** 排序号 */
    private Integer sortNo;

    /** 备注 */
    private String remark;
}
