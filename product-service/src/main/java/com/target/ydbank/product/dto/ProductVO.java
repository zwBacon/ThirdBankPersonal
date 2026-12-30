package com.target.ydbank.product.dto;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 产品台账列表与详情通用视图对象。
 * <p>
 * 依据《产品中心》11.3：列表展示产品要素与状态，并按当前状态计算可执行动作；
 * 「提交审批」仅在待审批且存在可用审批模板时出现。
 */
@Data
public class ProductVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 产品 ID */
    private Long id;

    /** 产品代码 */
    private String prodCode;

    /** 产品名称 */
    private String prodName;

    /** 产品类型 ID */
    private Long prodTypeId;

    /** 产品类型编码 */
    private String prodTypeCode;

    /** 产品类型名称 */
    private String prodTypeName;

    /** 所属目录 ID */
    private Long catalogId;

    /** 所属目录名称 */
    private String catalogName;

    /** 币种 */
    private String currency;

    /** 产品状态 */
    private String prodStatus;

    /** 字段定义版本快照 */
    private Integer fieldVersion;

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

    /** 申报提交时间 */
    private LocalDateTime declareSubmitTime;

    /** 发行信息是否补充完整：1-完整 / 0-未完整 */
    private Integer issueCompleteFlag;

    /** 上下架状态 */
    private String shelfStatus;

    /** 产品归属用户 userId */
    private Long ownerUserId;

    /** 创建人 userId */
    private Long createBy;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;

    /** 最近审批实例 ID */
    private Long approvalInstanceId;

    /** 最近审批实例编号 */
    private String approvalInstanceNo;

    /** 最近审批实例状态 */
    private String approvalStatus;

    /** 可执行动作清单 */
    private List<String> actions;
}
