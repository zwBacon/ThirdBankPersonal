package com.target.ydbank.product.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;

import java.io.Serializable;

/**
 * 可售产品视图查询条件：只读，按渠道与机构范围过滤。
 */
@Data
public class SaleProductQueryDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 产品名称，模糊匹配 */
    private String prodName;

    /** 产品代码，模糊匹配 */
    private String prodCode;

    /** 产品类型 ID */
    private Long prodTypeId;

    /** 渠道编码，仅匹配已发布该渠道的产品 */
    private String channelCode;

    /** 机构编码，仅匹配该机构可售的产品 */
    private String orgCode;

    /** 页码 */
    @Min(value = 1, message = "页码从 1 开始")
    private Integer pageNum = 1;

    /** 每页条数 */
    @Min(value = 1, message = "每页至少 1 条")
    @Max(value = 200, message = "每页最多 200 条")
    private Integer pageSize = 20;
}
