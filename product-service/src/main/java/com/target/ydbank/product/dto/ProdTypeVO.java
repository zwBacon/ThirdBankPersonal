package com.target.ydbank.product.dto;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 产品类型视图对象。
 * <p>
 * {@code fieldVersion} 为当前字段定义版本，新建产品时由快照接口固化到产品（R-024）。
 */
@Data
public class ProdTypeVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 产品类型 ID */
    private Long id;

    /** 产品类型编码 */
    private String prodTypeCode;

    /** 产品类型名称 */
    private String prodTypeName;

    /** 产品大类：DEPOSIT-存款 / FINANCE-理财 */
    private String category;

    /** 当前字段定义版本号 */
    private Integer fieldVersion;

    /** 排序号 */
    private Integer sortNo;

    /** 状态：ENABLED-启用 / DISABLED-停用 */
    private String status;

    /** 备注 */
    private String remark;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;
}
