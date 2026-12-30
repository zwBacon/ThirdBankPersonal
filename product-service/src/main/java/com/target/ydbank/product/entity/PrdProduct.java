package com.target.ydbank.product.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.target.ydbank.iam.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 产品主表，对应 prd_product：产品代码全局唯一，草稿态可改、提交后锁定、删除不释放（R-023）。
 * <p>
 * 依据《产品中心》11.3、11.4、《附录 A.3》、《附录 C》R-024、R-027：
 * {@code field_version} 为创建时快照的字段定义版本；金额利率类要素与基础信息冗余存储，
 * 供台账多条件查询、列表展示与导出。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("prd_product")
public class PrdProduct extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 产品代码，业务唯一，删除不释放 */
    private String prodCode;

    /** 产品名称 */
    private String prodName;

    /** 产品类型 ID */
    private Long prodTypeId;

    /** 产品类型编码快照 */
    private String prodTypeCode;

    /** 所属产品目录 ID */
    private Long catalogId;

    /** 币种，ISO 4217 代码 */
    private String currency;

    /** 产品状态，见 {@code ProductStatus} */
    private String prodStatus;

    /** 创建时快照的字段定义版本号 */
    private Integer fieldVersion;

    /** 起存金额 */
    private BigDecimal minAmount;

    /** 执行利率 */
    private BigDecimal execRate;

    /** 存期数值 */
    private Integer termValue;

    /** 存期单位：DAY-天 / MONTH-月 / YEAR-年 */
    private String termUnit;

    /** 发行起始日 */
    private LocalDate saleStartDate;

    /** 发行结束日 */
    private LocalDate saleEndDate;

    /** 起息日 */
    private LocalDate valueDate;

    /** 到期日 */
    private LocalDate maturityDate;

    /** 申报提交时间 */
    private LocalDateTime declareSubmitTime;

    /** 发行信息是否补充完整：1-完整 / 0-未完整 */
    private Integer issueCompleteFlag;

    /** 上下架状态：ON_SHELF-已上架 / OFF_SHELF-已下架 */
    private String shelfStatus;

    /** 产品归属用户 userId，用于数据范围过滤 */
    private Long ownerUserId;

    /** 备注 */
    private String remark;
}
