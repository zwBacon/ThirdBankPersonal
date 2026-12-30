package com.target.ydbank.product.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 字段定义版本清单项。
 */
@Data
public class FieldDefVersionVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 版本号 */
    private Integer defVersion;

    /** 该版本字段数量 */
    private Long fieldCount;

    /** 是否为当前版本 */
    private Boolean current;
}
