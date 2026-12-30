package com.target.ydbank.product.dto;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 产品类型字段定义快照。
 * <p>
 * 依据《附录 C》R-024：产品创建时快照字段定义版本，产品保存
 * {@code fieldVersion} 与当时的字段清单；此后字段定义的任何变更生成新版本，
 * 不影响已创建产品的快照内容。
 */
@Data
public class FieldDefSnapshotVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 产品类型 ID */
    private Long prodTypeId;

    /** 产品类型编码，供产品 {@code prod_type_code} 快照 */
    private String prodTypeCode;

    /** 快照的字段定义版本号，产品须原样保存 */
    private Integer fieldVersion;

    /** 该版本的字段定义清单 */
    private List<FieldDefVO> fields;
}
