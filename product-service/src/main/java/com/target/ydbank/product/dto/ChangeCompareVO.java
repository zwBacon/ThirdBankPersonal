package com.target.ydbank.product.dto;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 变更前后值比对结果。
 */
@Data
public class ChangeCompareVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 版本 ID */
    private Long versionId;

    /** 版本号 */
    private Integer versionNo;

    /** 变更状态 */
    private String changeStatus;

    /** 比对项清单 */
    private List<ChangeCompareItemVO> items;

    /** 发生变化的字段数 */
    private int changedCount;
}
