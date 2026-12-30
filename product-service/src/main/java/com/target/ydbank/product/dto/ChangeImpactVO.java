package com.target.ydbank.product.dto;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 存量业务影响评估结果：关键要素变更提交前须确认。
 */
@Data
public class ChangeImpactVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 版本 ID */
    private Long versionId;

    /** 涉及的关键要素字段编码 */
    private List<String> criticalFields;

    /** 涉及的关键要素字段名称 */
    private List<String> criticalFieldNames;

    /** 是否需确认存量业务影响 */
    private boolean confirmRequired;

    /** 影响提示文案 */
    private String tip;
}
