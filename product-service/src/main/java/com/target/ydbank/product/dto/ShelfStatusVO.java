package com.target.ydbank.product.dto;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 上下架状态视图：产品状态、渠道发布、可售机构与待执行计划。
 */
@Data
public class ShelfStatusVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 产品 ID */
    private Long productId;

    /** 产品代码 */
    private String prodCode;

    /** 产品名称 */
    private String prodName;

    /** 产品状态 */
    private String prodStatus;

    /** 上下架状态 */
    private String shelfStatus;

    /** 发行起始日 */
    private String saleStartDate;

    /** 发行结束日 */
    private String saleEndDate;

    /** 销售渠道与发布状态 */
    private List<ProductChannelVO> channels;

    /** 可售机构 */
    private List<SaleOrgVO> saleOrgs;

    /** 待执行的定时计划 */
    private List<ShelfPlanVO> pendingPlans;
}
