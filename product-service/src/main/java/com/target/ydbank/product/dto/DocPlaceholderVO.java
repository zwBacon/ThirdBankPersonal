package com.target.ydbank.product.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 文档模板占位符视图对象。
 */
@Data
public class DocPlaceholderVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 占位符 ID */
    private Long id;

    /** 占位符编码 */
    private String placeholderCode;

    /** 占位符显示名称 */
    private String placeholderName;

    /** 取数来源：SCRIPT-脚本字段 / FIELD-产品字段 / CONSTANT-常量 */
    private String sourceType;

    /** 映射的字段编码 */
    private String fieldCode;

    /** 默认值 */
    private String defaultValue;

    /** 是否已完成映射：1-已完成 / 0-未完成 */
    private Integer mappedFlag;

    /** 排序号 */
    private Integer sortNo;
}
