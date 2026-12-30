package com.target.ydbank.config.platform.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.target.ydbank.iam.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 字典类型，对应 plt_dict_type：全局字典由平台维护，模块字典仅本模块可见可改（R-021）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("plt_dict_type")
public class PltDictType extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 所属模块编码，数据按模块隔离 */
    private String moduleCode;

    /** 字典类型编码，模块内唯一 */
    private String dictTypeCode;

    /** 字典类型名称 */
    private String dictTypeName;

    /** 是否全局字典：1-是（业务模块只读）/ 0-否 */
    private Integer globalFlag;

    /** 状态：ENABLED-启用 / DISABLED-停用 */
    private String status;

    /** 备注 */
    private String remark;
}
