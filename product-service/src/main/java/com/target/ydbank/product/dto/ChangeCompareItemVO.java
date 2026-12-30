package com.target.ydbank.product.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 变更前后值比对项。
 */
@Data
public class ChangeCompareItemVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 字段编码 */
    private String fieldCode;

    /** 字段名称 */
    private String fieldName;

    /** 变更前值 */
    private String beforeValue;

    /** 变更后值 */
    private String afterValue;

    /** 是否发生变化 */
    private boolean changed;

    /** 是否关键要素（利率、期限、起存金额） */
    private boolean critical;
}
