package com.target.ydbank.product.dto;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 产品字段定义视图对象。
 */
@Data
public class FieldDefVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 字段定义 ID */
    private Long id;

    /** 所属产品类型 ID */
    private Long prodTypeId;

    /** 字段定义版本号 */
    private Integer defVersion;

    /** 字段编码 */
    private String fieldCode;

    /** 字段名称 */
    private String fieldName;

    /** 数据类型：STRING/NUMBER/AMOUNT/RATE/DATE/BOOLEAN/DICT */
    private String dataType;

    /** 所属阶段：DECLARE-申报 / ISSUE-发行 */
    private String stage;

    /** 所属分组 */
    private String groupName;

    /** 是否必填：1-必填 / 0-非必填 */
    private Integer requiredFlag;

    /** 校验规则 */
    private String validateRule;

    /** 字典来源编码 */
    private String dictTypeCode;

    /** 联动规则 */
    private String linkRule;

    /** 排序号 */
    private Integer sortNo;

    /** 状态：ENABLED-启用 / DISABLED-停用 */
    private String status;

    /** 备注 */
    private String remark;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;
}
