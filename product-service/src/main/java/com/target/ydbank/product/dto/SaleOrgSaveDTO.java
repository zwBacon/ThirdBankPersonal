package com.target.ydbank.product.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.io.Serializable;

/**
 * 可售机构保存请求：整体替换产品可售机构清单。
 */
@Data
public class SaleOrgSaveDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 机构编码 */
    @NotBlank(message = "机构编码不能为空")
    private String orgCode;

    /** 机构名称 */
    private String orgName;

    /** 排序号 */
    private Integer sortNo;

    /** 备注 */
    private String remark;
}
