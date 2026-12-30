package com.target.ydbank.product.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 申报表单字段回显：由产品快照的字段定义与已保存要素组合而来。
 */
@Data
public class ProductFieldVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 字段编码 */
    private String fieldCode;

    /** 字段名称 */
    private String fieldName;

    /** 数据类型 */
    private String dataType;

    /** 所属阶段 */
    private String stage;

    /** 字段分组 */
    private String groupName;

    /** 是否必填：1-必填 / 0-非必填 */
    private Integer requiredFlag;

    /** 字典来源编码 */
    private String dictTypeCode;

    /** 校验规则 */
    private String validateRule;

    /** 排序号 */
    private Integer sortNo;

    /** 字段值 */
    private String fieldValue;
}
