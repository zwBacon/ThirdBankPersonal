package com.target.ydbank.product.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.target.ydbank.iam.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 产品扩展要素，对应 prd_product_ext：按字段定义逐行存储，字段集合随产品类型变化。
 * <p>
 * 依据《附录 A.3》、《附录 C》R-024：每行记录创建时的字段定义版本号、分组与排序快照；
 * 字段值统一以字符串存储，按字段定义的数据类型解析。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("prd_product_ext")
public class PrdProductExt extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 所属产品 ID */
    private Long productId;

    /** 字段编码 */
    private String fieldCode;

    /** 字段值，统一以字符串存储 */
    private String fieldValue;

    /** 所属阶段：DECLARE-申报 / ISSUE-发行 */
    private String stage;

    /** 字段定义版本号快照 */
    private Integer fieldVersion;

    /** 字段分组快照 */
    private String groupName;

    /** 排序号，升序排列 */
    private Integer sortNo;

    /** 备注 */
    private String remark;
}
