package com.target.ydbank.config.platform.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 字典项视图对象。
 */
@Data
public class DictItemVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 字典项 ID */
    private Long id;

    /** 所属模块编码 */
    private String moduleCode;

    /** 所属字典类型 ID */
    private Long dictTypeId;

    /** 字典项编码 */
    private String itemCode;

    /** 字典值 */
    private String itemValue;

    /** 字典项显示名 */
    private String itemLabel;

    /** 排序号 */
    private Integer sortNo;

    /** 启用标记：1-启用 / 0-停用 */
    private Integer enabledFlag;

    /** 备注 */
    private String remark;
}
