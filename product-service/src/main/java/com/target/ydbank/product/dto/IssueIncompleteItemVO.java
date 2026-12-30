package com.target.ydbank.product.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 发行信息未完成项：完整性判定结果的可视化条目（R-025）。
 */
@Data
public class IssueIncompleteItemVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 字段分组 */
    private String groupName;

    /** 字段编码 */
    private String fieldCode;

    /** 字段名称 */
    private String fieldName;

    /** 未完成原因：REQUIRED-必填未填 / INVALID-取值格式非法 / RULE-不满足校验规则 */
    private String reason;

    /** 原因说明 */
    private String message;
}
