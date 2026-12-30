package com.target.ydbank.config.platform.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 参数视图对象。
 */
@Data
public class ParamVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 参数 ID */
    private Long id;

    /** 所属模块编码 */
    private String moduleCode;

    /** 参数键，不可修改 */
    private String paramKey;

    /** 参数名称 */
    private String paramName;

    /** 参数值 */
    private String paramValue;

    /** 默认值 */
    private String defaultValue;

    /** 参数类型 */
    private String paramType;

    /** 可选值清单 */
    private String valueOptions;

    /** 是否可修改：1-可修改 / 0-只读 */
    private Integer editableFlag;

    /** 排序号 */
    private Integer sortNo;

    /** 状态：ENABLED-启用 / DISABLED-停用 */
    private String status;

    /** 备注 */
    private String remark;

    /** 乐观锁版本号 */
    private Integer version;
}
