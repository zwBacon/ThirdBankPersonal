package com.target.ydbank.product.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.target.ydbank.iam.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 产品类型，对应 prd_type：决定字段集合、附件清单与校验规则。
 * <p>
 * 依据《产品中心》11.2、《附录 A.3》、《附录 C》R-024：
 * {@code field_version} 为当前字段定义版本游标，产品创建时快照该版本。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("prd_type")
public class PrdType extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 产品类型编码，全局唯一 */
    private String prodTypeCode;

    /** 产品类型名称 */
    private String prodTypeName;

    /** 产品大类：DEPOSIT-存款 / FINANCE-理财 */
    private String category;

    /** 当前字段定义版本号，产品创建时快照 */
    private Integer fieldVersion;

    /** 排序号，升序排列 */
    private Integer sortNo;

    /** 状态：ENABLED-启用 / DISABLED-停用 */
    private String status;

    /** 备注 */
    private String remark;
}
