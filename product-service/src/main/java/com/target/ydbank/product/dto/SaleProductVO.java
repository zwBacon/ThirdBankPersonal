package com.target.ydbank.product.dto;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 可售产品视图对象：仅包含已上架可售产品的基本信息。
 */
@Data
public class SaleProductVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 产品 ID */
    private Long id;

    /** 产品代码 */
    private String prodCode;

    /** 产品名称 */
    private String prodName;

    /** 产品类型编码 */
    private String prodTypeCode;

    /** 产品类型名称 */
    private String prodTypeName;

    /** 币种 */
    private String currency;

    /** 起存金额 */
    private BigDecimal minAmount;

    /** 执行利率 */
    private BigDecimal execRate;

    /** 存期数值 */
    private Integer termValue;

    /** 存期单位 */
    private String termUnit;

    /** 发行起始日 */
    private LocalDate saleStartDate;

    /** 发行结束日 */
    private LocalDate saleEndDate;

    /** 起息日 */
    private LocalDate valueDate;

    /** 到期日 */
    private LocalDate maturityDate;

    /** 已发布渠道编码 */
    private List<String> channelCodes;

    /** 可售机构编码 */
    private List<String> orgCodes;
}
