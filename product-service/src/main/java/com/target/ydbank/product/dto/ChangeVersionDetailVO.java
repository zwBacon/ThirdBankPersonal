package com.target.ydbank.product.dto;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.util.List;

/**
 * 产品变更版本详情：版本信息、变更项比对与存量影响评估。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ChangeVersionDetailVO extends ChangeVersionVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 变更项比对 */
    private List<ChangeCompareItemVO> items;

    /** 需确认存量业务影响的关键要素 */
    private List<String> criticalFields;
}
