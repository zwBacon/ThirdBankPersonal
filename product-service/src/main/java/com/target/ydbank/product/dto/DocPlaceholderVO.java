package com.target.ydbank.product.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 文档模板占位符视图对象：占位符与取数逻辑结果字段的映射关系。
 */
@Data
public class DocPlaceholderVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 占位符 ID */
    private Long id;

    /** 占位符编码，即模板中的 ${编码} */
    private String placeholderCode;

    /** 占位符显示名称 */
    private String placeholderName;

    /** 映射的取数逻辑结果字段编码 */
    private String fieldCode;

    /** 是否已完成映射：1-已完成 / 0-未完成 */
    private Integer mappedFlag;

    /** 排序号 */
    private Integer sortNo;
}
