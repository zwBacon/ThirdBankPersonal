package com.target.ydbank.product.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.target.ydbank.iam.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 可售机构，对应 prd_product_sale_org：上架前须配置，可售产品视图按机构过滤。
 * <p>
 * 说明书未定义可售机构维护界面，按上下架管理页配置处理（见 docs/progress.md [待确认]）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("prd_product_sale_org")
public class PrdProductSaleOrg extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 所属产品 ID */
    private Long productId;

    /** 可售机构编码 */
    private String orgCode;

    /** 机构名称快照 */
    private String orgName;

    /** 排序号 */
    private Integer sortNo;

    /** 备注 */
    private String remark;
}
