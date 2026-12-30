package com.target.ydbank.config.platform.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 字典类型视图对象。
 */
@Data
public class DictTypeVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 字典类型 ID */
    private Long id;

    /** 所属模块编码 */
    private String moduleCode;

    /** 字典类型编码 */
    private String dictTypeCode;

    /** 字典类型名称 */
    private String dictTypeName;

    /** 是否全局字典：1-是（业务模块只读）/ 0-否 */
    private Integer globalFlag;

    /** 状态：ENABLED-启用 / DISABLED-停用 */
    private String status;

    /** 备注 */
    private String remark;

    /** 是否只读：非本模块的全局字典只读（R-020） */
    private Boolean readonly;
}
